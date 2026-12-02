# Дорожная карта — Участник B: «Игровая логика»

**Роль в системе:** создание турниров, приглашения, раунды, голосование, глобальный турнир — ядро домена.

---

## Шаг B1. Создание турнира + приглашения

**Цель:** понять жизненный цикл турнира от создания до приёма приглашений.

### Домен
| Класс | Зачем смотреть |
|---|---|
| `tournaments/domain/Tournament.java` | Агрегат: статус-машина (DRAFT → OPEN → RUNNING → FINISHED/CANCELLED) |
| `tournaments/domain/Invitation.java` | Агрегат: приглашение → accept/decline |
| `tournaments/domain/TournamentEntry.java` | Агрегат: заявка на участие |
| `tournaments/domain/ReservationStatus.java` | Статусы резервирования |

### Логика (Application)
| Класс | Зачем смотреть |
|---|---|
| `tournaments/application/TournamentAdministrationService.java` | Создание, открытие, отмена турнира |
| `tournaments/application/InvitationService.java` | Приглашения, принятие, отклонение |
| `tournaments/application/PlantEligibilityService.java` | Резервирование/подтверждение/освобождение растений |

### Инфраструктура
| Класс | Зачем смотреть |
|---|---|
| `tournaments/adapter/in/web/TournamentController.java` | REST: CRUD турниров |
| `tournaments/adapter/in/web/InvitationController.java` | REST: приглашения |
| `tournaments/adapter/out/plants/InProcessPlantEligibility.java` | ACL: вызов `plants.api.PlantEligibility` |

### Ключевой вопрос
Как `Invitation.accept()` → резерв растения → заявка READY?

---

## Шаг B2. Старт + раунды + выбывание

**Цель:** понять, как турнир переходит в RUNNING и как работают раунды.

### Домен
| Класс | Зачем смотреть |
|---|---|
| `tournaments/domain/VotingWindow.java` | Агрегат: раунд, окно голосования, статус |
| `tournaments/domain/EliminationAlgorithm.java` | Агрегат: алгоритм выбывания худших |
| `tournaments/domain/RoundElimination.java` | Агрегат: раунд + элиминация |

### Логика (Application)
| Класс | Зачем смотреть |
|---|---|
| `tournaments/application/StartTournamentService.java` | Старт: проверка minParticipants → RUNNING |
| `tournaments/application/AdvanceGlobalCompetitionService.java` | Продвижение раундов, закрытие окон |

### Инфраструктура
| Класс | Зачем смотреть |
|---|---|
| `tournaments/adapter/in/web/DemoJobsController.java` | Демо-ручка `run-due` для тестирования |

---

## Шаг B3. Голосование

**Цель:** как участники голосуют в раундах, как считаются дельты.

### Домен
| Класс | Зачем смотреть |
|---|---|
| `tournaments/domain/Vote.java` | Агрегат: LIKE/DISLIKE, дельты счёта |
| `tournaments/domain/VotingWindow.java` | Окно: `[opensAt, closesAt)`, статус |

### Логика (Application)
| Класс | Зачем смотреть |
|---|---|
| `tournaments/application/VotingService.java` | `cast()`, `remove()`, смена знака, повтор |
| `tournaments/application/VotingQueryService.java` | Запрос голосов |

### Инфраструктура
| Класс | Зачем смотреть |
|---|---|
| `tournaments/adapter/in/web/VotingController.java` | REST: `PUT/DELETE /windows/{id}/entries/{id}/vote` |
| `tournaments/adapter/out/abuse/LoggingAbuseSignals.java` | Сигналы абуза (самолосование) |

### Ключевой вопрос
Как дельты счёта работают: новый голос +1/−1, смена знака ±2, повтор 0, удаление — компенсация?

---

## Шаг B4. Глобальный турнир + гео-отбор

**Цель:** самый сложный сценарий — постоянный турнир с гео-кластерами.

### Домен (tournaments)
| Класс | Зачем смотреть |
|---|---|
| `tournaments/domain/QualificationEpoch.java` | Агрегат: эпоха отбора |

### Домен (geo)
| Класс | Зачем смотреть |
|---|---|
| `geo/domain/ClusterSnapshot.java` | Агрегат: снапшот кластера |
| `geo/domain/ClusterMember.java` | Value Object: участник кластера |
| `geo/domain/Geohash.java` | Value Object: геохэш |
| `geo/domain/ClusteringPolicy.java` | Порт: интерфейс кластеризации |

### Логика (geo)
| Класс | Зачем смотреть |
|---|---|
| `geo/domain/GeohashClusteringPolicy.java` | Реализация через геохэш |

### Логика (tournaments)
| Класс | Зачем смотреть |
|---|---|
| `tournaments/application/SubmitGlobalEntryService.java` | Подача заявки в глобальный турнир |
| `tournaments/application/WithdrawGlobalEntryService.java` | Снятие из очереди |
| `tournaments/application/AdvanceGlobalCompetitionService.java` | Закрытие эпох, промоушн в финал |

### Инфраструктура
| Класс | Зачем смотреть |
|---|---|
| `tournaments/adapter/in/web/GlobalController.java` | REST: `/api/v1/global` |
| `geo/adapter/out/persistence/` | JPA-репозитории для кластеров |

### Ключевой вопрос
Как гео-кластеры → квалификация → финал? Как работает `min(n−1, max(1, floor(n·f)))` выбывание?

---

## Шаг B5. Гостевые сессии

**Цель:** как неавторизованные пользователи получают доступ.

### Домен
| Класс | Зачем смотреть |
|---|---|
| `tournaments/domain/GuestSession.java` | Агрегат: IP, TTL, токен |

### Логика
| Класс | Зачем смотреть |
|---|---|
| `tournaments/application/GuestSessionService.java` | Создание и поиск сессии |
| `tournaments/application/FixedWindowRateLimiter.java` | Лимит 10/мин на IP |

### Инфраструктура
| Класс | Зачем смотреть |
|---|---|
| `tournaments/adapter/in/web/GuestSessionController.java` | REST: `POST /guest-sessions` |

---

## Итого по треку B

```
tournaments (турниры)
  ├── Tournament.java — агрегат, статус-машина
  ├── Invitation.java — приглашения
  ├── TournamentEntry.java — заявки
  ├── VotingWindow.java — раунды
  ├── Vote.java — голоса
  ├── QualificationEpoch.java — глобальный турнир
  └── GuestSession.java — гости

Логика
  ├── TournamentAdministrationService — CRUD турниров
  ├── InvitationService — приглашения
  ├── StartTournamentService — старт
  ├── VotingService — голосование
  ├── AdvanceGlobalCompetitionService — глобальный турнир
  └── PlantEligibilityService — резервирование (стыковка с A)

Инфраструктура
  ├── TournamentController — REST
  ├── VotingController — REST
  ├── GlobalController — REST
  ├── InvitationController — REST
  ├── GuestSessionController — REST
  └── DemoJobsController — демо-ручки

ACL-адаптеры
  ├── InProcessPlantEligibility → plants.api.PlantEligibility
  ├── InProcessPlantDirectory → plants.api.PlantDirectory
  ├── InProcessPlantLifecycle → plants.api.PlantLifecycle
  └── InProcessParticipantDirectory → identity.api.UserDirectory
```
