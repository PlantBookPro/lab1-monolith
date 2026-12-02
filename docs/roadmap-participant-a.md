# Дорожная карта — Участник A: «Входные данные»

**Роль в системе:** пользователи, их файлы, растения — всё, что создаётся до начала турниров.

---

## Шаг A1. Регистрация и профиль (`identity`)

**Цель:** понять, как в системе идентифицируется пользователь и как это используется.

### Домен
| Класс | Зачем смотреть |
|---|---|
| `identity/domain/User.java` | Агрегат: роли, статус, координаты, хеш пароля |
| `identity/domain/Email.java` | Value Object: email |
| `identity/domain/GeoPoint.java` | Value Object: координаты |

### Логика (Application)
| Класс | Зачем смотреть |
|---|---|
| `identity/application/MyProfileService.java` | UseCase: получить/обновить свой профиль |
| `identity/application/ResolveActorService.java` | UseCase: определить текущего субъекта из контекста |
| `identity/application/BootstrapAdminService.java` | UseCase: создание первого админа из ENV |

### Инфраструктура
| Класс | Зачем смотреть |
|---|---|
| `identity/adapter/in/web/MeController.java` | REST: `GET /me`, `PUT /me/location` |
| `identity/adapter/in/web/DemoHeaderCurrentActorProvider.java` | Как `X-Demo-User-Id` превращается в `CurrentActor` |

### Ключевой вопрос
Как `X-Demo-User-Id` → `CurrentActor` → `User` в домене?

---

## Шаг A2. Загрузка изображений (`media`)

**Цель:** понять, как файлы попадают в систему и проверяются.

### Домен
| Класс | Зачем смотреть |
|---|---|
| `media/domain/MediaAsset.java` | Агрегат: владелец, байты, отпечаток, разрешение |
| `media/domain/ImageAnalyzer.java` (порт) | Интерфейс анализа изображения |
| `media/domain/ImageFingerprinter.java` | Порт: вычисление отпечатка |

### Логика (Application)
| Класс | Зачем смотреть |
|---|---|
| `media/application/MediaAssetService.java` | UseCase: загрузить, скачать, удалить |

### Инфраструктура
| Класс | Зачем смотреть |
|---|---|
| `media/adapter/in/web/MediaController.java` | REST: `POST /files` (multipart) |
| `media/adapter/out/storage/LocalFileStorage.java` | Реализация хранения на диске |
| `media/adapter/out/image/JavaxImageAnalyzer.java` | Проверка формата и разрешения |

---

## Шаг A3. Растения (`plants`)

**Цель:** подача заявки, модерация, резервирование.

### Домен
| Класс | Зачем смотреть |
|---|---|
| `plants/domain/Plant.java` | Агрегат: владелец, asset, модерация, статус жизни |
| `plants/domain/ImageReusePolicy.java` | Политика повторного использования изображений |
| `plants/domain/PlantReservation.java` | Агрегат: резервирование изображения |
| `plants/domain/ImageRestriction.java` | Агрегат: cooldown / permanent ban |
| `plants/domain/ModerationStatus.java` | PENDING → APPROVED/REJECTED |
| `plants/domain/LifeStatus.java` | ALIVE → DEAD |

### Логика (Application)
| Класс | Зачем смотреть |
|---|---|
| `plants/application/PlantService.java` | `submit()` — подача заявки, публикация `PlantSubmittedEvent` |
| `plants/application/PlantModerationService.java` | Запись решения модерации |
| `plants/application/PlantLifecycleService.java` | Регистрация гибели |
| `plants/application/PlantEligibilityService.java` | Резервирование/подтверждение/освобождение |

### Инфраструктура
| Класс | Зачем смотреть |
|---|---|
| `plants/adapter/in/web/PlantController.java` | REST: CRUD растений, модерация |
| `plants/adapter/out/media/InProcessMediaGateway.java` | ACL: вызов `media.api.MediaAssets` |

---

## Шаг A4. Публичные API-контракты для других контекстов

| Класс | Зачем смотреть |
|---|---|
| `identity/api/UserDirectory.java` | Другие контексты читают пользователей |
| `plants/api/PlantDirectory.java` | Другие контексты ищут растения |
| `plants/api/PlantModeration.java` | Moderation записывает решения |
| `plants/api/PlantLifecycle.java` | Регистрация гибели |

---

## Итого по треку A

```
identity (пользователи)
  ├── User.java — агрегат
  ├── MyProfileService — логика
  └── MeController — REST

media (файлы)
  ├── MediaAsset.java — агрегат
  ├── MediaAssetService — логика
  └── LocalFileStorage — диск

plants (растения)
  ├── Plant.java — агрегат
  ├── PlantService — логика
  ├── PlantEligibilityService — резервирование
  └── PlantController — REST

Публичные контракты
  ├── UserDirectory.java
  ├── PlantDirectory.java
  ├── PlantModeration.java
  └── PlantLifecycle.java
```
