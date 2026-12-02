# Plant Arena — Lab 1 Monolith (NESSY Instructions)

## Project Overview

**Plant Arena** — модульный монолит на Spring Boot 4.0.8 / Java 21 для лабораторной работы №1.
Домен: турниры растений с профилями, загрузкой изображений, автоматической модерацией через ONNX-модель (MobileNetV2), закрытыми турнирами с приглашениями, глобальным турниром с географическим отбором, голосованием и лентой новостей.

**Архитектура:** DDD-монолит в одном Maven-модуле. Bounded contexts реализованы как пакеты:
- `identity` — пользователи, роли, гостевые сессии
- `media` — загрузка/удаление файлов, хранение на диске
- `plants` — заявки на растения, модерация, архивация
- `moderation` — автоматическое распознавание через ONNX Runtime
- `tournaments` — закрытые турниры с приглашениями, раундами, резервами
- `geo` — географический отбор для глобального турнира
- `feed` — лента новостей с HMAC-курсором
- `shared` — технические утилиты
- `config` — конфигурация

**Границы контекстов** проверяются ArchUnit-тестами (`com.plantarena.architecture`).

**Хранилище:** одна PostgreSQL (12+), схема на каждый контекст, миграции Flyway по каталогам контекстов.
**Медиа:** локальная файловая система (`MEDIA_STORAGE_ROOT`, по умолчанию `./storage/media`).

## Building and Running

### Локальная разработка

```bash
# Запуск через Docker (рекомендуется)
docker compose up --build
# Swagger UI: http://localhost:8080/swagger-ui/index.html

# Или напрямую (нужна локальная PostgreSQL)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Bootstrap-админ (первый запуск)
BOOTSTRAP_ADMIN_EMAIL=admin@test.com BOOTSTRAP_ADMIN_PASSWORD=password ./mvnw spring-boot:run
```

### Проверка

```bash
# Полная проверка: unit + integration + ArchUnit + JaCoCo (LINE ≥ 70%)
./mvnw verify

# Только ONNX-инференс на эталонных фото
./mvnw verify -P inference
```

### Тесты

```bash
# Только unit-тесты
./mvnw test

# Только integration-тесты (Failsafe + Testcontainers)
./mvnw verify -DskipTests=false -DfailIfNoTests=false

# Группы тестов
./mvnw verify -Dtest="!inference"   # исключить inference
./mvnw verify -P inference          # только inference-тесты
```

## Development Conventions

### Git workflow
- Ветки: `feat/...`, `fix/...`, `test/...`, `docs/...`, `refactor/...`
- Conventional Commits
- Тесты коммитятся вместе с реализацией или раньше
- `main` всегда зелёный (`./mvnw verify`)
- Push в `main` — только по явной команде

### Код и тесты
- **JaCoCo gate:** LINE coverage ≥ 70% (обязательно)
- **ArchUnit:** запрещены циклы и межконтекстные зависимости
- Каждое допущение домена покрыто именованным тестом
- Integration-тесты работают на Testcontainers PostgreSQL
- Разделение: Surefire (unit/application), Failsafe (integration/acceptance)

### Пакетный неймспейс
- Основной: `com.plantarena` (проектный стандарт)
- ⚠️ **Не использовать** `ru.tcsbank.*` или `com.piromant.cashbackbest` — это из другого проекта

### Документация
- Глоссарий: `docs/domain/glossary.md`
- Context map: `docs/domain/context-map.md`
- Агрегаты: `docs/domain/aggregates.md`
- ER-диаграмма: `docs/domain/er-diagram.md`
- ADR: `docs/domain/adr/`
- Требования: `docs/requirements.md`
- Задание: `docs/assignment-lab1.md`
- Демо-сценарии: `docs/demo/scenarios.md`
- Дорожная карта: `docs/plans/2026-09-23-roadmap.md`

## Key Files

| Файл | Назначение |
|---|---|
| `pom.xml` | Maven-конфиг: Spring Boot 4.0.8, Java 21, ONNX, Flyway, JaCoCo, ArchUnit |
| `docker-compose.yml` | PostgreSQL 17 + приложение, healthchecks, volumes |
| `Dockerfile` | Multi-stage build: Maven → JRE-рантайм |
| `src/main/java/com/plantarena/` | Исходный код по DDD-пакетам |
| `src/main/resources/db/migration/` | Flyway-миграции по контекстам |
| `src/test/java/com/plantarena/` | Unit, integration, ArchUnit-тесты |
| `scripts/happy-path-review.sh` | Автоматизированный прогон API |
| `.env.example` | Пример переменных окружения |

## API Quick Reference

| Эндпоинт | Описание |
|---|---|
| `POST /api/v1/files` | Загрузка изображения (multipart, ≤10 MiB) |
| `GET /api/v1/files/{id}` | Скачивание файла |
| `POST /api/v1/plants` | Подача заявки на растение |
| `GET /api/v1/plants/{id}/moderation` | Статус модерации |
| `POST /api/v1/tournaments` | Создание турнира |
| `POST /api/v1/tournaments/{id}/invitations` | Приглашение |
| `POST /api/v1/global/entries` | Заявка в глобальный турнир |
| `PUT /api/v1/windows/{id}/entries/{id}/vote` | Голосование |
| `GET /api/v1/feed` | Лента новостей (cursor-based) |
| `POST /api/v1/guest-sessions` | Создание гостевой сессии |

## Demo Identification (ADR-005)

- `X-Demo-User-Id: <UUID>` — идентифицированный пользователь (dev/test)
- `X-Guest-Token` — токен гостевой сессии
- Отсутствие заголовка = гость

## Environment Variables

| Переменная | По умолчанию | Описание |
|---|---|---|
| `DB_USERNAME` | `postgres` | Пользователь PostgreSQL |
| `DB_PASSWORD` | `postgres` | Пароль PostgreSQL |
| `MEDIA_STORAGE_ROOT` | `./storage/media` | Каталог хранения файлов |
| `FEED_CURSOR_SECRET` | `dev-only-cursor-secret` | Секрет для HMAC курсоров |
| `BOOTSTRAP_ADMIN_EMAIL` | — | Email первого админа |
| `BOOTSTRAP_ADMIN_PASSWORD` | — | Пароль первого админа |
| `SPRING_PROFILES_ACTIVE` | `dev` | Spring profile |
