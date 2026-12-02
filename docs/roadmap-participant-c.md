# Дорожная карта — Участник C: «Модерация, гости, лента»

**Роль в системе:** автоматическая модерация растений, обработка гостей, агрегация ленты из всех контекстов.

---

## Шаг C1. Автоматическая модерация растений

**Цель:** понять, как `PlantSubmittedEvent` запускает распознавание и как решение применяется.

### Домен (moderation)
| Класс | Зачем смотреть |
|---|---|
| `moderation/domain/ModerationJob.java` | Агрегат: растение, asset, статус, попытки |
| `moderation/domain/ModerationJobStatus.java` | PENDING → PROCESSING → DONE |
| `moderation/domain/ModerationReasonCode.java` | PLANT_DETECTED / NOT_A_PLANT |

### Домен (plants)
| Класс | Зачем смотреть |
|---|---|
| `plants/domain/ModerationStatus.java` | PENDING → APPROVED/REJECTED |

### Логика (moderation)
| Класс | Зачем смотреть |
|---|---|
| `moderation/application/CreateModerationJobService.java` | Создание задания из события |
| `moderation/application/ProcessModerationJobsService.java` | Обработка очереди, backoff (1с → 2с → … → кап 1ч) |
| `moderation/application/ApplyModerationResultService.java` | Применение результата к Plant |

### Инфраструктура (moderation)
| Класс | Зачем смотреть |
|---|---|
| `moderation/adapter/in/jobs/ModerationJobPoller.java` | `@Scheduled` poller каждые 2с, батч 10 |
| `moderation/adapter/in/events/PlantSubmittedHandler.java` | Слушает `PlantSubmittedEvent`, создаёт задание |

### Ключевой вопрос
Как `PlantSubmittedEvent` → `ModerationJob` → решение → `Plant` обновлён? Что такое backoff и почему ошибка распознавателя — не решение?

---

## Шаг C2. ONNX-классификатор

**Цель:** понять, как работает автоматическое распознавание растений.

### Логика
| Класс | Зачем смотреть |
|---|---|
| `moderation/application/ProcessModerationJobsService.java` | Вызов классификатора, обработка `ClassifierUnavailableException` |

### Инфраструктура
| Класс | Зачем смотреть |
|---|---|
| `moderation/adapter/out/classifier/OnnxPlantClassifier.java` | ONNX Runtime + MobileNetV2 (~13 МБ) |

### Конфигурация
| Класс | Зачем смотреть |
|---|---|
| `config/ModerationWiringConfig.java` | Как создаётся бин `PlantClassifier`, `@EnableScheduling` |

---

## Шаг C3. Лента новостей (`feed`)

**Цель:** понять кросс-контекстный query-сценарий — feed агрегирует из tournaments, plants, identity.

### Домен
| Класс | Зачем смотреть |
|---|---|
| `feed/domain/FeedCard.java` | Агрегат: карточка (окно, entry, растение, владелец) |
| `feed/domain/FeedCursor.java` | Value Object: HMAC-подписанный курсор |
| `feed/domain/FeedOrdering.java` | Value Object: псевдослучайный порядок |
| `feed/domain/FeedCardQuery.java` | Query object для SQL |

### Логика (Application)
| Класс | Зачем смотреть |
|---|---|
| `feed/application/FeedService.java` | UseCase: получить ленту с курсором |
| `feed/application/FeedProjectionService.java` | Проекция данных в DTO |
| `feed/application/FeedCursorCodec.java` | HMAC-кодировщик/декодировщик курсора |

### Инфраструктура
| Класс | Зачем смотреть |
|---|---|
| `feed/adapter/in/web/FeedController.java` | REST: `GET /feed?limit=20&cursor=...` |
| `feed/adapter/out/tournaments/InProcessVotingDirectory.java` | ACL: запрос к турнирам |
| `feed/adapter/out/plants/InProcessPlantCatalog.java` | ACL: запрос к растениям |
| `feed/adapter/out/identity/InProcessOwnerDirectory.java` | ACL: запрос к пользователям |
| `feed/adapter/out/tournaments/InProcessGuestSessions.java` | ACL: гостевые сессии |
| `feed/adapter/in/events/VotingWindowOpenedHandler.java` | Слушает `VotingWindowOpenedEvent` |
| `feed/adapter/in/events/VotingWindowClosedHandler.java` | Слушает `VotingWindowClosedEvent` |

### Ключевой вопрос
Как HMAC-курс обеспечивает безопасность и keyset-пагинацию? Откуда берутся карточки и почему нет total count?

---

## Шаг C4. Архитектурные контракты (ACL)

### Что такое ACL (Anti-Corruption Layer)

Когда контекст A зависит от контекста B:
- A определяет **порт** (интерфейс) в `application/port/out/`
- A реализует порт в `adapter/out/` через **публичный API** B (`api/`)
- A **не зависит** от domain-типов B — только от его API-контрактов

### Таблица ACL для ленты

| Порт (feed defines) | ACL-адаптер (feed implements) | API-контракт (кто владеет) | Зачем |
|---|---|---|---|
| `VotingDirectory` | `InProcessVotingDirectory` | `tournaments.api.FeedDirectory` | Найти голосованные entry и участвовавшие турниры |
| `PlantCatalog` | `InProcessPlantCatalog` | `plants.api.PlantDirectory` | Найти растение по ID (title, assetId, lifeStatus) |
| `OwnerDirectory` | `InProcessOwnerDirectory` | `identity.api.UserDirectory` | Найти displayName владельца |
| `GuestSessions` | `InProcessGuestSessions` | `tournaments.api.GuestSessionDirectory` | Проверить гостевой токен |

### Почему ACL-адаптеры живут в `adapter.out` feed, а не в tournaments/plants/identity?

Потому что feed **определяет свой контракт** (порт). tournaments не знает, что feed ему нужен — feed сам решает, какие данные ему нужны из tournaments. Это принцип **Dependency Inversion**: feed зависит от абстракции, которую сам определяет.

### События (inbound)

| Слушатель | Событие (от кого) | Что делает |
|---|---|---|
| `VotingWindowOpenedHandler` | `tournaments.api.event.VotingWindowOpenedEvent` | Создаёт карточки |
| `VotingWindowClosedHandler` | `tournaments.api.event.VotingWindowClosedEvent` | Удаляет карточки |

---

## Итого по треку C

```
moderation (модерация)
  ├── ModerationJob.java — агрегат
  ├── CreateModerationJobService — создание задания
  ├── ProcessModerationJobsService — обработка очереди + backoff
  ├── ApplyModerationResultService — применение к Plant
  ├── ModerationJobPoller — @Scheduled poller
  └── PlantSubmittedHandler — слушатель события

ONNX-классификатор
  └── OnnxPlantClassifier — MobileNetV2

feed (лента)
  ├── FeedCard.java — агрегат
  ├── FeedCursor.java — HMAC-курсор
  ├── FeedService — логика
  ├── FeedProjectionService — проекция в DTO
  ├── FeedCursorCodec — HMAC
  ├── FeedController — REST
  ├── InProcessVotingDirectory — ACL → tournaments
  ├── InProcessPlantCatalog — ACL → plants
  ├── InProcessOwnerDirectory — ACL → identity
  ├── InProcessGuestSessions — ACL → tournaments
  ├── VotingWindowOpenedHandler — слушатель события
  └── VotingWindowClosedHandler — слушатель события

Архитектурные контракты (ACL)
  ├── UserDirectory → InProcessParticipantDirectory
  ├── MediaAssets → InProcessMediaContentGateway
  ├── PlantDirectory → InProcessPlantDirectory
  ├── PlantModeration → InProcessPlantModerationGateway
  ├── PlantLifecycle → InProcessPlantLifecycle
  ├── PlantEligibility → InProcessPlantEligibility
  ├── FeedDirectory → InProcessVotingDirectory
  └── GuestSessionDirectory → InProcessGuestSessions
```
