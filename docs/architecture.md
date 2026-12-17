# Архитектура Plant Arena (лаба №4 — микросервисы, Kafka, S3)

Монолит лабы №1 декомпозирован на 9 доменных сервисов (`identity`, `file`,
`media`, `plants`, `moderation`, `geo`, `tournaments`, `feed`, `notification`) +
инфраструктуру (Eureka, Config Server, Spring Cloud Gateway, 3-брокерный кластер
Kafka KRaft и MinIO S3). Синхронные запросы выполняются по Feign/HTTP через
Eureka, а события и команды жизненного цикла доставляются через Kafka
(Transactional Outbox → Kafka → Consumer Inbox + DLT).

## Общая диаграмма

```mermaid
graph TD
    client[Клиент / Bruno / Swagger]

    subgraph infra
        eureka[eureka-server<br/>:8761]
        config[config-server<br/>:8888]
        kafka[Kafka Cluster x3<br/>kafka-1..3 :9092]
        minio[(MinIO S3<br/>:9000 / :9001)]
    end

    gateway[api-gateway<br/>:8080]

    subgraph services
        identity[identity-service<br/>:8081]
        files[file-service<br/>:8089]
        media[media-service<br/>:8082]
        plants[plants-service<br/>:8083]
        moderation[moderation-service<br/>:8084]
        geo[geo-service<br/>:8085]
        tournaments[tournaments-service<br/>:8086]
        feed[feed-service<br/>:8087]
        notification[notification-service<br/>:8088]
    end

    postgres[(postgres:5432<br/>9 БД)]

    client -->|/api/v1/**| gateway
    gateway -->|lb://| identity & files & media & plants & tournaments & feed & notification
    eureka -. регистрация/lookup .-> gateway & identity & files & media & plants & moderation & geo & tournaments & feed & notification
    config -. конфигурация .-> identity & files & media & plants & moderation & geo & tournaments & feed & notification
    identity & files & media & plants & moderation & geo & tournaments & feed & notification --> postgres
    files --> minio
    media & plants & moderation & tournaments & feed & notification -.->|Outbox / Inbox| kafka
```

Gateway маршрутизирует `/api/v1/**` по префиксам путей (tournaments, feed,
plants, media, storage/files, notifications, identity) на `lb://<service>` через
Eureka; прямые маршруты `/<service>/swagger-ui/**`, `/<service>/v3/api-docs/**`
и ресурсы Swagger со `StripPrefix=1` — для агрегированного Swagger UI
(9 сервисов). Автоматические discovery-маршруты отключены; внутренние API через
gateway недоступны. Запросы с сегментами `.`/`..` отклоняются до
маршрутизации. Конфигурация: `api-gateway/src/main/resources/application.yml`.

## Граф синхронных зависимостей Feign (направление вызовов)

```mermaid
graph LR
    identity[identity]
    files[file]
    media[media]
    plants[plants]
    moderation[moderation]
    geo[geo]
    tournaments[tournaments]
    feed[feed]
    notification[notification]

    files -->|actor| identity
    media -->|actor; S3 objects| identity & files
    plants -->|actor; metadata/claim false| identity & media
    moderation -->|content| media
    tournaments -->|actor/profile/location; plant/reserve/confirm; clusters| identity & plants & geo
    feed -->|actor/profile; plant; voted/participated/guest-session| identity & plants & tournaments
    notification -->|actor| identity
```

Текстом (потребитель → поставщики):

| Сервис (Feign-клиент) | Вызывает | Что берёт |
|---|---|---|
| file, media, plants, tournaments, feed, notification | identity | `CurrentActor` по userId (при проверке JWT) |
| media | file | сохранение/чтение/удаление байтов объектов в MinIO S3 |
| plants | media | метаданные asset, первичный `claim(false)` (ADR-008) |
| moderation | media | байты файла для инференса ONNX |
| tournaments | identity | профиль, локация |
| tournaments | plants | растение, резерв/подтверждение (`release` в tx — через Kafka) |
| tournaments | geo | кластеризация эпохи (ADR-012) |
| feed | identity | публичный профиль |
| feed | plants | публичные данные растения |
| feed | tournaments | оценённые entry, турниры участия, гостевая сессия |

Направления совпадают с допустимыми зависимостями context map
(«Потребитель владеет своим портом»): у каждого сервиса свой Feign-клиент
со своими view-записями в `api.client`, in-process ACL-адаптеры лабы №1
заменены без изменения домена и application.

## База данных — по сервису

Один контейнер PostgreSQL 17, **база на сервис** (не схема на контекст,
как в монолите) — `scripts/docker/init-databases.sql` / `scripts/local/create-databases.sql`.
Миграции Flyway перенесены без изменений (`classpath:db/migration`,
схема внутри БД = имени контекста).

| Сервис | База / хранилище | Доступ |
|---|---|---|
| identity-service | `identity` | JDBC (`JdbcClient`) |
| media-service | `media` | JDBC (`JdbcClient`) |
| plants-service | `plants` | JDBC (`JdbcClient`) |
| moderation-service | `moderation` | JDBC (`JdbcClient`) |
| tournaments-service | `tournaments` | JPA + JDBC (`Blocking` — ADR-014) |
| geo-service | `geo` | R2DBC (миграции — JDBC Flyway) |
| feed-service | `feed` | JDBC (`JdbcClient`, WebFlux) |
| notification-service | `notifications` | JDBC (`JdbcClient`) |
| file-service | `files` + MinIO S3 (`plant-arena-files`) | JDBC (`JdbcClient`) + AWS S3 SDK v2 |

## Порты

| Компонент | Порт |
|---|---|
| api-gateway | 8080 |
| identity-service | 8081 |
| media-service | 8082 |
| plants-service | 8083 |
| moderation-service | 8084 |
| geo-service | 8085 |
| tournaments-service | 8086 |
| feed-service | 8087 |
| notification-service | 8088 |
| file-service | 8089 |
| eureka-server | 8761 |
| config-server | 8888 |
| minio (S3 API / Console) | 9000 / 9001 |
| kafka-1, kafka-2, kafka-3 | 9092 (внутри compose-сети) |
| postgres | 5432 (внутри compose-сети) |

## Доставка событий (лаба №4 — Kafka Outbox/Inbox)

| Событие / команда | Издатель → Потребитель | Топик Kafka (`RF=3`, `min.ISR=2`) | Идемпотентность |
|---|---|---|---|
| `PlantSubmitted` | plants → moderation | `plant.moderation.v1` | `inbox_event` + `findLatestByPlantId` |
| `ModerationDecisionRecorded` | moderation → plants | `plant.moderation.v1` | `inbox_event` + no-op/stale по статусу |
| `PlantModerationDecided` | plants → tournaments, notification | `plant.moderation.v1` | `inbox_event` (`UNIQUE(event_id)`) |
| `MediaClaimPublicityUpdated`, `MediaClaimReleased` | plants → media | `media.claims.v1` | `inbox_event` + idempotent upsert/delete |
| `RegisterPlantDeathRequested`, `ReleasePlantReservationRequested` | tournaments → plants | `plant.lifecycle.v1` | `inbox_event` + DEAD/RELEASED статус |
| `PlantDied` | plants → notification | `plant.lifecycle.v1` | `inbox_event` (`UNIQUE(event_id)`) |
| `VotingWindowOpened`, `VotingWindowClosed` | tournaments → feed | `tournament.lifecycle.v1` | `inbox_event` + upsert/delete по `windowId` |
| `InvitationCreated`, `TournamentStarted`, `EntryEliminated`, `TournamentFinished` | tournaments → notification | `tournament.lifecycle.v1` | `inbox_event` (`UNIQUE(event_id)`) |
| `NotificationRequested` | (любой) → notification | `notification.requests.v1` | `inbox_event` (`UNIQUE(event_id)`) |
| retry заданий модерации | moderation (внутренний) | `ModerationJobPoller` (fixedDelay 2с, backoff 1с→…→кап 1ч) | по состоянию задания |

Ошибочные сообщения после исчерпания retry в `DefaultErrorHandler` отправляются в соответствующие DLT-топики (`*-dlt`).

## Стеки сервисов

| Сервис | Web | Доступ к данным |
|---|---|---|
| identity, file, media, plants, moderation, notification | Spring MVC | `JdbcClient` |
| tournaments | WebFlux | JPA + JDBC (`shared-webflux.Blocking`, ADR-014) |
| geo | WebFlux | R2DBC |
| feed | WebFlux | `JdbcClient` |

Общие модули: `shared-lib` (security, ApiError, события — без веб-стека),
`shared-web` (servlet-фильтры/обработчик), `shared-webflux` (reactive-аналоги)
— ADR-017.

## Расширение в лабе №4 (Kafka, уведомления и file-service)

- **3-брокерный Kafka-кластер (KRaft):** `kafka-1`, `kafka-2`, `kafka-3` с
  топиками `plant.moderation.v1`, `plant.lifecycle.v1`,
  `tournament.lifecycle.v1`, `media.claims.v1`, `notification.requests.v1` и
  `-dlt` (`partitions=3`, `replication-factor=3`, `min.insync.replicas=2`).
- **Асинхронное межсервисное взаимодействие (Outbox → Kafka → Inbox):**
  - `plants-service` → `moderation-service` (`PlantSubmitted` в `plant.moderation.v1` вместо polling)
  - `moderation-service` → `plants-service` (`ModerationDecisionRecorded` в `plant.moderation.v1`)
  - `plants-service` → `tournaments-service` & `notification-service` (`PlantModerationDecided` в `plant.moderation.v1`)
  - `tournaments-service` → `plants-service` (`RegisterPlantDeathRequested`, `ReleasePlantReservationRequested` в `plant.lifecycle.v1`)
  - `plants-service` → `notification-service` (`PlantDied` в `plant.lifecycle.v1`)
  - `tournaments-service` → `feed-service` (`VotingWindowOpened`, `VotingWindowClosed` в `tournament.lifecycle.v1`)
  - `tournaments-service` → `notification-service` (`InvitationCreated`, `TournamentStarted`, `EntryEliminated`, `TournamentFinished` в `tournament.lifecycle.v1`)
  - `plants-service` → `media-service` (`MediaClaimPublicityUpdated`, `MediaClaimReleased` в `media.claims.v1`)
- **`notification-service` (`:8088`, БД `notifications`):** потребляет события
  из Kafka с дедупликацией по `inbox_event` и отдаёт `/api/v1/notifications/**` через Gateway.
- **`file-service` (`:8089`, БД `files` + MinIO S3):** выделенный сервис загрузки,
  хранения и получения файлов (`/api/v1/storage/files/**` и `/internal/storage/files/**`),
  хранящий бинарные объекты (включая изображения растений) в S3-бакете `plant-arena-files`
  (MinIO `:9000`); `media-service` делегирует хранение байтов через `RemoteFileServiceStorage`.

### Диаграмма потоков через Kafka (лаба №4)

```mermaid
flowchart LR
    plants["plants-service<br/>(Outbox / Inbox)"]
    mod["moderation-service<br/>(Outbox / Inbox)"]
    tourn["tournaments-service<br/>(Outbox / Inbox)"]
    media["media-service<br/>(Inbox)"]
    feed["feed-service<br/>(Inbox)"]
    notif["notification-service<br/>(Inbox)"]

    subgraph kafka["Kafka Cluster: kafka-1, kafka-2, kafka-3 (RF=3, min.ISR=2)"]
        t_mod["topic: plant.moderation.v1"]
        t_claims["topic: media.claims.v1"]
        t_life["topic: plant.lifecycle.v1"]
        t_tourn["topic: tournament.lifecycle.v1"]
        t_notif["topic: notification.requests.v1"]
    end

    plants -.->|"через Kafka: PlantSubmitted"| t_mod
    t_mod -.->|"через Kafka: PlantSubmitted"| mod

    mod -.->|"через Kafka: ModerationDecisionRecorded"| t_mod
    t_mod -.->|"через Kafka: ModerationDecisionRecorded"| plants

    plants -.->|"через Kafka: PlantModerationDecided"| t_mod
    t_mod -.->|"через Kafka: PlantModerationDecided"| tourn
    t_mod -.->|"через Kafka: PlantModerationDecided"| notif

    plants -.->|"через Kafka: PublicityUpdated, ClaimReleased"| t_claims
    t_claims -.->|"через Kafka: обновить/снять claim"| media

    tourn -.->|"через Kafka: RegisterPlantDeath, ReleaseReservation"| t_life
    t_life -.->|"через Kafka: гибель / снятие резерва"| plants

    plants -.->|"через Kafka: PlantDied"| t_life
    t_life -.->|"через Kafka: PlantDied"| notif

    tourn -.->|"через Kafka: WindowOpened, WindowClosed"| t_tourn
    t_tourn -.->|"через Kafka: обновить карточки ленты"| feed

    tourn -.->|"через Kafka: Invite, Start, Eliminated, Finish"| t_tourn
    t_tourn -.->|"через Kafka: уведомления по турнирам"| notif

    t_notif -.->|"через Kafka: NotificationRequested"| notif
```

### Базы данных и синхронные HTTP / Feign-запросы (лаба №4)

```mermaid
flowchart TB
    client["Клиент / Swagger UI"] -->|"HTTP /api/v1/**"| gw["api-gateway :8080"]

    gw --> identity["identity-service :8081"]
    gw --> files["file-service :8089"]
    gw --> media["media-service :8082"]
    gw --> plants["plants-service :8083"]
    gw --> tourn["tournaments-service :8086"]
    gw --> feed["feed-service :8087"]
    gw --> notif["notification-service :8088"]

    identity <-->|"JDBC"| db_id[("DB: identity")]
    files <-->|"JDBC + S3 API"| db_files[("DB: files + MinIO S3")]
    media <-->|"JDBC"| db_media[("DB: media")]
    plants <-->|"JDBC"| db_plants[("DB: plants")]
    mod["moderation-service :8084"] <-->|"JDBC"| db_mod[("DB: moderation")]
    geo["geo-service :8085"] <-->|"R2DBC"| db_geo[("DB: geo")]
    tourn <-->|"JPA / JDBC"| db_tourn[("DB: tournaments")]
    feed <-->|"JdbcClient"| db_feed[("DB: feed")]
    notif <-->|"JDBC"| db_notif[("DB: notifications")]

    media -->|"Feign: сохранить/скачать байты"| files
    plants -->|"Feign: metadata, claim(false)"| media
    mod -->|"Feign: байты фото для ONNX"| media
    tourn -->|"Feign: getPlant, reserve, confirm"| plants
    tourn -->|"Feign: assignClusters"| geo
    tourn -->|"Feign: profile, location"| identity
    feed -->|"Feign: voted, participated, guest"| tourn
    feed -->|"Feign: getPlant"| plants
    feed -->|"Feign: getProfile"| identity
```

Интерактивная версия диаграммы также сохранена в `docs/architecture-dataflow.html`.
