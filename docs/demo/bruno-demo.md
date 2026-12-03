# Демо турнира через Bruno

Bootstrap-админ создаёт модератора, модератор — трёх участников. Каждый
загружает изображение и подаёт растение. В закрытом турнире сначала
выбывает пользователь 3, затем пользователь 2; побеждает пользователь 1.

## Подготовка

1. Запустить `docker compose up -d --build`; проверить
   http://localhost:8080/actuator/health.
2. Открыть `PlantArena API` в Bruno и выбрать окружение Local.
3. В Local заполнить `adminUserId` актуальным UUID bootstrap-админа:

```bash
docker compose exec postgres psql -U postgres -d identity -t -A -c \
  "select id from identity.app_user where email_normalized = 'admin@plantarena.local'"
```

Все переключения ниже выполняются в выбранном окружении Local: его
значения перекрывают значения коллекции. У повторяющихся переменных
активен ровно один слот; остальные отключены. Каждый ID вписывается в
свой слот один раз. При переходе между пользователями нужно переключать
слоты, а повторно копировать один ID в несколько переменных больше не нужно.

| Переменная | Что выбирает |
|---|---|
| `adminUserId` | Bootstrap-админ |
| `moderatorUserId` | Модератор, он же организатор турнира |
| `userId` ×3 | Пользователь 1, 2 или 3: профиль, владелец файла и растения, приглашённый, голосующий |
| `assetId`, `plantId`, `invitationId`, `entryId` ×3 | Соответствующий ресурс пользователя 1, 2 или 3 |
| `imageFilePath` ×6 | Изображение пользователя для закрытого или глобального турнира |
| `windowId` ×2 | Окно первого или второго раунда |

При голосовании `userId` выбирает голосующего, а `entryId` — цель голоса.
Эти слоты могут относиться к разным пользователям.

Docker Compose включает профиль `dev` у tournaments-service. Дедлайны
обрабатывает scheduler; для ручного запуска доступен Demo jobs / Run due
jobs с `adminUserId` или `moderatorUserId`. `run-due` обрабатывает турниры
и окна; автоматическую модерацию он не запускает.

## Модератор и пользователи

1. **Identity / Create user - Admin**: выбрать слоты `newUserEmail` и
   `newUserDisplayName` для модератора. Ответ `id` сохранить только в
   `moderatorUserId`.
2. **Identity / Grant moderator role - Admin**: адресат уже берётся из
   `moderatorUserId`.
3. **Identity / Create user - Moderator** выполнить для пользователей 1–3,
   переключая слоты email и имени. Каждый ответ `id` сохранить только в
   соответствующий слот `userId`.
4. Для глобального турнира каждый пользователь также выполняет
   **Identity / Update my location - User** со своим слотом `userId`.

## Растения

Повторить для пользователя N, выбрав его слоты `userId`, `imageFilePath`,
`assetId`, `plantId` и `plantTitle`:

| Шаг | Запрос | Результат |
|---|---|---|
| 1 | Files / Upload image - Owner | Ответ `id` → `assetId` пользователя N |
| 2 | Plants / Submit plant - Owner | Ответ `id` → `plantId` пользователя N |
| 3 | Plants / Get plant moderation status - Owner | Дождаться APPROVED / PLANT_DETECTED |

Модерация автоматическая: moderation-service опрашивает PENDING-растения
каждые 5 с и обрабатывает задания каждые 2 с. При PENDING повторить запрос
позже. Результат зависит от содержимого изображения; для воспроизводимого
примера есть `moderation-service/src/test/resources/moderation/reference/daisy.jpg`.

## Турнир и приглашения

1. **Tags / Create tag - Moderator**: сохранить `id` в `tagId`, указать
   `tagIdsJson` как `["<tagId>"]`.
2. **Tournaments / Create tournament - Moderator**: установить
   `registrationDeadline` на несколько минут вперёд в UTC,
   `roundDurationSeconds` = `30`, `eliminationFraction` = `0.5`,
   `minParticipants` = `2`. Ответ `id` → `tournamentId`.
3. **Tournaments / Open registration - Organizer**: использует тот же
   `moderatorUserId`, ответ REGISTRATION_OPEN.
4. **Tournaments / Invite user - Organizer** выполнить ×3, переключая
   только `userId`. ID приглашений сохранить в слоты `invitationId`.
5. Для каждого пользователя выбрать его `userId`, `invitationId`,
   `plantId` и выполнить **Invitations / Accept invitation - Invitee**.
   Одобренное растение даёт READY; ожидающее модерацию —
   ACCEPTED_PENDING_MODERATION, затем READY после одобрения.

## Старт и голосование

После дедлайна scheduler запускает турнир. Проверить **Tournaments / Get
tournament - Organizer** → RUNNING, затем **List tournament entries -
Organizer** → три ACTIVE-записи. Их `id` сохранить в слоты `entryId`.

**Tournaments / List tournament rounds - Participant** возвращает `id`
открытого окна. Сохранить его в `windowId` первого раунда.

Выполнить **Voting / Cast vote - Participant**:

| Слот `userId` | Слот `entryId` | `voteValue` |
|---|---|---|
| Пользователь 1 | Пользователь 3 | DISLIKE |
| Пользователь 2 | Пользователь 3 | DISLIKE |
| Пользователь 3 | Пользователь 1 | LIKE |

После `closesAt` дождаться второго окна, сохранить его ID в слот
`windowId` второго раунда. Пользователи 1 и 3 голосуют DISLIKE против
`entryId` пользователя 2. Выбывший пользователь 3 сохраняет право голоса.

После закрытия второго окна проверить:

- **Get tournament - Organizer** → FINISHED.
- **List tournament results - Organizer** → победил entry пользователя 1.
- **Plants / Get plant - Owner**: растение пользователя 1 — ALIVE,
  пользователей 2 и 3 — DEAD.

## Повторный прогон

Для новых пользователей нужны уникальные email. Изображения проигравших
навсегда запрещены для соответствующих владельцев: использовать другие
изображения или новых пользователей. Перед созданием турнира снова
установить будущий `registrationDeadline`.
