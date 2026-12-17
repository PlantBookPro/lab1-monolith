# Context Map — границы bounded contexts

Источник: `docs/requirements.md`, разделы 4.2–4.3. В лабе №1 направления
зависимостей проверялись ArchUnit-тестом `ContextBoundaryTest` (перенесён в
`monolith-reference`); в лабе №2 границы контекстов — отдельные сервисы,
направления зависимостей реализованы Feign-клиентами (см. «Эволюция» и
`docs/architecture.md`).

## Диаграмма контекстов (направления зависимостей)

```mermaid
graph TD
    identity[identity<br/>пользователи, роли, CurrentActor]
    media[media<br/>MediaAsset, отпечатки, FileStorage]
    geo[geo<br/>кластеризация, ClusterSnapshot]
    plants[plants<br/>Plant, запреты, резервы]
    moderation[moderation<br/>ModerationJob, классификатор]
    tournaments[tournaments<br/>турниры, окна, голоса, счёт]
    feed[feed<br/>лента, проекция карточек]

    media -->|ACL: store/load/delete байтов| files[file-service<br/>StoredFile, S3 ObjectStorage]
    plants -->|ACL: метаданные asset, claim(false)/Kafka| media
    moderation -->|ACL: PlantSubmitted / recordDecision (Kafka)| plants
    moderation -->|ACL: loadContent (байты)| media
    tournaments -->|ACL: CurrentActor, UserDirectory| identity
    tournaments -->|ACL: PlantEligibility, PlantDirectory, PlantLifecycle (Kafka)| plants
    tournaments -->|ACL: ClusteringGateway| geo
    feed -->|read-порты| tournaments
    feed -->|read-порты| plants
    feed -->|read-порты| media
    feed -->|read-порты| identity
    notifications[notification-service<br/>Notification, Inbox] -.->|Kafka: moderation, lifecycle, tournaments| plants & tournaments
```

## Допустимые зависимости (раздел 4.3 требований)

| Контекст | Может обращаться к `api` контекстов | Тип отношения |
|---|---|---|
| identity | — | Upstream для всех; Open Host Service (CurrentActor, публичный профиль, `UserDirectory` — итерация 5) |
| files | — | Upstream для media; хранение бинарных объектов в MinIO S3 |
| media | files | Downstream к `file-service` (`ObjectStorage`); Upstream для plants, moderation, feed |
| geo | — | Upstream для tournaments; получает координаты во входной команде, сам identity не читает |
| plants | media | Customer–Supplier; ACL над `MediaAsset`, команды задействованности `MediaAssetClaims` (ADR-008: `claim(false)` Feign, `claim(true)`/`release` через Kafka `media.claims.v1`) |
| moderation | plants, media | Downstream: подписан на `PlantSubmitted` (Kafka `plant.moderation.v1`), решение командой `ModerationDecisionRecorded` (Kafka `plant.moderation.v1`); байты файла — `media.api.MediaAssets.loadContent` (ACL adapter.out.media) |
| tournaments | identity, plants, geo | Downstream; ACL `PlantEligibility`, `PlantDirectory`, `ParticipantDirectory`, `ClusteringGateway`; подписан на `PlantModerationDecided` (Kafka `plant.moderation.v1`); публикует `TournamentStarted`, `EntryEliminated`, `TournamentFinished`, `InvitationCreated`, `VotingWindowOpened`, `VotingWindowClosed` (Outbox → Kafka `tournament.lifecycle.v1`); гибель и снятие резерва — Outbox → Kafka `plant.lifecycle.v1` |
| feed | tournaments, plants, media, identity | Downstream, только чтение через read-порты + проекция из Kafka `tournament.lifecycle.v1` |
| notifications | — | Downstream-потребитель Kafka (`plant.moderation.v1`, `plant.lifecycle.v1`, `tournament.lifecycle.v1`, `notification.requests.v1`) с дедупликацией по `inbox_event` |

Правило: контекст использует **только пакет `api`** другого контекста и только
из своих адаптеров (`adapter.out.<ctx>` / `adapter.in.events`). `domain` и
`application` контекста не импортируют другие контексты вообще.

## Правила, устраняющие циклы (дословно из требований)

- plants не знает о moderation и tournaments. Когда создан `Plant`, plants
  публикует событие `PlantSubmitted`; moderation создаёт задание, подписавшись
  на него. Решение moderation передаёт командой `plants.api.PlantModeration.recordDecision(...)`.
- plants публикует `PlantModerationDecided` (APPROVED/REJECTED); tournaments
  подписан на него и переводит заявку (READY / возврат в INVITED).
- tournaments сообщает о гибели командой `plants.api.PlantLifecycle.registerDeath(...)`,
  а не записью в таблицы plants.
- Потребитель владеет своим портом (Consumer-driven): например,
  `tournaments.application.port.out.PlantEligibility` с собственными типами
  ответа; адаптер `tournaments.adapter.out.plants.InProcessPlantEligibility`
  вызывает `plants.api` и переводит его DTO в модель tournaments (ACL).
  В лабе №2 меняется только этот адаптер.
- plants сообщает media о задействованности и публичности файла командами
  `media.api.MediaAssetClaims.claim/release`; media хранит задействованность,
  но не знает о растениях (ADR-008) — plantId это ключ команды, не ссылка.

## Таблица взаимодействий

| Инициатор | Получатель | Взаимодействие | Тип | Синхронность | Лаба №2 | Лаба №4 (текущее состояние) |
|---|---|---|---|---|---|---|
| media | files | `store` / `load` / `delete` бинарных объектов (MinIO S3) | запрос/команда | синхронно | локальный диск (`LocalFileStorage`) | Feign (`RemoteFileServiceStorage`) → MinIO S3 |
| plants | media | метаданные `MediaAsset` по assetId | запрос через `media.api` | синхронно | Feign | Feign |
| plants | media | `MediaAssetClaims.claim(false)` (проверка конфликта при подаче) | команда | синхронно | Feign + компенсация | Feign |
| plants | media | `MediaClaimPublicityUpdated` (`claim(true)` при одобрении), `MediaClaimReleased` (при архивации) | событие/команда | асинхронно | Feign | Outbox → Kafka `media.claims.v1` → Inbox |
| plants | moderation | публикация `PlantSubmitted` | событие | асинхронно | polling (`GET /internal/plants?moderationStatus=PENDING`) | Outbox → Kafka `plant.moderation.v1` → Inbox |
| moderation | plants | `ModerationDecisionRecorded` (`PlantModeration.recordDecision`) | команда-событие | асинхронно | HTTP-команда | Outbox → Kafka `plant.moderation.v1` → Inbox |
| moderation | media | байты файла для ONNX-инференса | запрос через `media.api` | синхронно | Feign | Feign |
| tournaments | identity | `CurrentActor`, публичный профиль, координаты | запрос | синхронно | Feign | Feign |
| tournaments | plants | `PlantEligibility.reserveSubmission/confirmEligibility`, `PlantDirectory.findById` | команда/запрос | синхронно | Feign + saga | Feign + saga (`release` при откате tx — Feign fallback) |
| tournaments | plants | `ReleasePlantReservationRequested` (при отказе/отмене/закрытии окна в tx) | команда | асинхронно | Feign | Outbox → Kafka `plant.lifecycle.v1` → Inbox |
| plants | tournaments | публикация `PlantModerationDecided` (перевод заявки) | событие | асинхронно | AFTER_COMMIT relay → HTTP | Outbox → Kafka `plant.moderation.v1` → Inbox |
| tournaments | plants | `RegisterPlantDeathRequested` (`PlantLifecycle.registerDeath` при закрытии окна) | команда | асинхронно | Feign с повтором | Outbox → Kafka `plant.lifecycle.v1` → Inbox |
| tournaments | geo | `ClusteringGateway.assignClusters` (кластеризация состава эпохи) | команда/запрос | синхронно | Feign | Feign |
| scheduler (tournaments) | `AdvanceGlobalCompetitionUseCase` | границы глобального режима | вызов use case | in-process | scheduler сервиса | scheduler сервиса |
| tournaments | feed | проекция карточек по `VotingWindowOpened` / `VotingWindowClosed` | событие | асинхронно | AFTER_COMMIT relay → HTTP | Outbox → Kafka `tournament.lifecycle.v1` → Inbox |
| feed | tournaments | read `FeedDirectory`, `GuestSessionDirectory` | запрос | синхронно | ReactiveFeign | ReactiveFeign |
| feed | plants, identity | публичные данные растения, профиль владельца | запрос | синхронно | Feign | Feign |
| plants, tournaments | notifications | `PlantModerationDecided`, `PlantDied`, `InvitationCreated`, `TournamentStarted`, `EntryEliminated`, `TournamentFinished`, `NotificationRequested` | событие | асинхронно | отсутствовало | Kafka (`plant.moderation.v1`, `plant.lifecycle.v1`, `tournament.lifecycle.v1`, `notification.requests.v1`) → Inbox |

## Способ выполнения обязательных последствий (раздел 10.3)

- Одобрение модерации → перевод заявки в READY: синхронно в той же транзакции
  координирующим use case применения решения модерации.
- Гибель растений при закрытии окна: синхронно в той же транзакции закрытия окна
  через команды `plants.api`.
- `@TransactionalEventListener(AFTER_COMMIT)` и `@Async` — только для
  необязательных побочных эффектов (уведомления, журнал), никогда для инвариантов.

## Эволюция (лаба №1 → лаба №2 → лаба №4)

**Лаба №1 (модульный монолит).** Все контексты — пакеты одного приложения:
in-process ACL-адаптеры вызывают `api`-фасады соседних контекстов в той же
транзакции; события — Spring ApplicationEvents (in-process, синхронно в tx).

**Лаба №2 (микросервисы, текущее состояние).** Контекст = сервис
(`docs/architecture.md`):

- Синхронные запросы/команды через `api` — **Feign/HTTP** вместо in-process
  ACL: у потребителя свой Feign-клиент со своими view-типами (порты
  `adapter.out.<ctx>` не изменились, изменилась только реализация адаптера).
  Контракты — `docs/api-contracts/`.
- События — **HTTP-команды**: plants → tournaments `PlantModerationDecided`
  (AFTER_COMMIT-relay, идемпотентная команда), tournaments → feed проекции
  окон (POST/DELETE). Синхронные связки в одной tx стали saga/компенсациями
  (резерв → confirm/release) и идемпотентными командами с повтором.
- `PlantSubmitted` → moderation — **polling** (moderation опрашивает
  PENDING-растения раз в 5с); retry заданий — внутренний poller (2с).
- Транзакции «одна tx — один агрегат одного сервиса»: обязательные
  межсервисные последствия — идемпотентные команды (ADR-015).

**Лаба №4 (текущее состояние).** Transactional Outbox → Kafka (3 брокера, `replication-factor=3`, `min.insync.replicas=2`) → Consumer Inbox (`UNIQUE(event_id)`) + DLT (`*-dlt`): топики `plant.moderation.v1`, `plant.lifecycle.v1`, `tournament.lifecycle.v1`, `media.claims.v1`, `notification.requests.v1`; добавлены `notification-service` и `file-service` (MinIO S3). Домен и application не меняются — заменены только адаптеры доставки (`OutboxIntegrationEventPublisher`, `KafkaOutboxPlantModerationGateway`, `KafkaOutboxPlantLifecycle`, `RemoteFileServiceStorage`). Вне текущего объёма остаётся только `anti-doping-service` (за портом `AbuseSignals`).
