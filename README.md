# Запуск проекта

## Требования

- Java 17
- Maven 3.9+
- Docker с Docker Compose

## Запуск PostgreSQL

```bash
docker compose up -d
```

Flyway автоматически применит все ещё не выполненные миграции из `db/migration`.

## Подготовка тестовых данных

```bash
docker compose --profile test-data run --rm seed
```

Команда удаляет данные из `users`, `friend_requests` и `friendships`, затем создаёт пять пользователей:

```text
U1 = 00000000-0000-0000-0000-000000000001
U2 = 00000000-0000-0000-0000-000000000002
U3 = 00000000-0000-0000-0000-000000000003
U4 = 00000000-0000-0000-0000-000000000004
U5 = 00000000-0000-0000-0000-000000000005
```

### Функциональные требования

| № | Название |
|---|---|
| ФТ-01 | Регистрация без приглашения |
| ФТ-02 | Выдача персонального реферального кода |
| ФТ-03 | Получение своего реферального кода |
| ФТ-04 | Регистрация по приглашению |
| ФТ-05 | Фиксация пригласившего |
| ФТ-06 | Просмотр приглашённых пользователей |
| ФТ-08 | Отправка заявки в друзья |
| ФТ-09 | Просмотр входящих заявок |
| ФТ-10 | Просмотр исходящих заявок |
| ФТ-11 | Принятие заявки в друзья |
| ФТ-12 | Отклонение заявки в друзья |
| ФТ-13 | Отмена отправленной заявки |
| ФТ-14 | Просмотр списка друзей |
| ФТ-15 | Удаление из друзей |
| ФТ-16 | Проверка входных данных и обработка ошибок |
| ФТ-17 | Идентификация пользователя и проверка прав |

### Нефункциональные требования

| № | Название |
|---|---|
| НФТ-01 | PostgreSQL с постоянным томом и сохранением данных после перезапуска |
| НФТ-02 | Транзакционность регистрации по коду и принятия заявки |
| НФТ-03 | Обеспечение уникальности ограничениями базы данных |


## Архитектура и модель данных

![Архитектура приложения](docs/design.png)


Приложение разделено на слои:

- `Controller` регистрирует REST-операции, проверяет формат входных данных и формирует HTTP-ответы;
- `Service` содержит правила регистрации, реферальных связей, заявок и дружбы;
- `Repository` задаёт интерфейсы хранения данных;
- `JdbcRepository` выполняет SQL-запросы к PostgreSQL;
- Guice связывает интерфейсы с реализациями, а Flyway применяет миграции при запуске окружения.

Основные таблицы:

| Таблица | Назначение | Ключевые ограничения |
|---|---|---|
| `users` | Пользователи, их реферальные коды и пригласившие | Уникальные `login` и `referral_code`; `invited_by_id` ссылается на `users` |
| `friend_requests` | История заявок в друзья | Статусы `pending`, `accepted`, `rejected`, `cancelled`; не более одной открытой заявки для пары |
| `friendships` | Текущие дружеские связи | Неупорядоченная пара хранится один раз в каноническом порядке |

Принятие заявки изменяет её статус и создаёт дружескую связь в одной транзакции. Удаление дружбы затрагивает только `friendships`: реферальная связь в `users.invited_by_id` и история заявок сохраняются.
 
## REST API

Заголовок `X-User-Id` не нужен только для `/health`, `/api/register` и `/api/register/join`. Для остальных операций он должен содержать UUID текущего пользователя.

| Метод | Эндпоинт | Операция | Успешный ответ |
|---|---|---|---|
| GET | `/health` | Проверить доступность сервиса | `200` |
| POST | `/api/register` | Зарегистрироваться без приглашения | `200` + ID и реферальный код |
| POST | `/api/register/join` | Зарегистрироваться по реферальному коду | `200` + ID пригласившего |
| GET | `/api/me/referral-code` | Получить свой реферальный код | `200` |
| GET | `/api/me/inviter` | Получить ID пригласившего | `200` |
| GET | `/api/me/referrals` | Получить список приглашённых пользователей | `200` |
| POST | `/api/friend-requests` | Отправить заявку в друзья | `200` + ID заявки |
| GET | `/api/me/friend-requests/incoming` | Получить входящие открытые заявки | `200` |
| GET | `/api/me/friend-requests/outgoing` | Получить исходящие заявки | `200` |
| POST | `/api/friend-requests/{requestId}/accept` | Принять заявку и создать дружбу | `200` |
| POST | `/api/friend-requests/{requestId}/reject` | Отклонить заявку | `200` |
| POST | `/api/friend-requests/{requestId}/cancel` | Отменить свою заявку | `200` |
| GET | `/api/me/friends` | Получить список друзей | `200` |
| DELETE | `/api/me/friends/{friendId}` | Удалить дружескую связь | `204` |
| GET | `/me` | Получить данные текущего пользователя | `200` |
| GET | `/users/{id}` | Получить свои данные по ID | `200` |

### Curl-запросы для всех эндпоинтов

В примерах используются тестовые ID из `reset_and_seed.sql`:

```bash
BASE_URL="http://localhost:8080"
U1="00000000-0000-0000-0000-000000000001"
U2="00000000-0000-0000-0000-000000000002"
```

#### Проверка сервиса

```bash
curl -i "${BASE_URL}/health"
```

#### Регистрация без приглашения

```bash
curl -i -X POST "${BASE_URL}/api/register" \
  -H "Content-Type: application/json" \
  -d '{"login":"user6"}'
```

#### Регистрация по реферальному коду

Код можно передать в JSON:

```bash
curl -i -X POST "${BASE_URL}/api/register/join" \
  -H "Content-Type: application/json" \
  -d '{"login":"user7","referralCode":"DEMO0001"}'
```

Или в ссылке:

```bash
curl -i -X POST "${BASE_URL}/api/register/join?ref=DEMO0001" \
  -H "Content-Type: application/json" \
  -d '{"login":"user8"}'
```

#### Получение реферального кода

```bash
curl -i "${BASE_URL}/api/me/referral-code" \
  -H "X-User-Id: ${U1}"
```

#### Получение пригласившего

```bash
curl -i "${BASE_URL}/api/me/inviter" \
  -H "X-User-Id: ${U2}"
```

#### Получение списка приглашённых

```bash
curl -i "${BASE_URL}/api/me/referrals" \
  -H "X-User-Id: ${U1}"
```

#### Отправка заявки в друзья

```bash
curl -i -X POST "${BASE_URL}/api/friend-requests" \
  -H "Content-Type: application/json" \
  -H "X-User-Id: ${U1}" \
  -d "{\"recipientId\":\"${U2}\"}"
```

#### Просмотр входящих заявок

```bash
curl -i "${BASE_URL}/api/me/friend-requests/incoming" \
  -H "X-User-Id: ${U2}"
```

#### Просмотр исходящих заявок

```bash
curl -i "${BASE_URL}/api/me/friend-requests/outgoing" \
  -H "X-User-Id: ${U1}"
```

#### Принятие заявки получателем

Идентификатор запроса в друзья
```bash
REQUEST_ID="ИДЕНТИФИКАТОР"
```

```bash
curl -i -X POST "${BASE_URL}/api/friend-requests/${REQUEST_ID}/accept" \
  -H "X-User-Id: ${U2}"
```

#### Отклонение заявки получателем

```bash
curl -i -X POST "${BASE_URL}/api/friend-requests/${REQUEST_ID}/reject" \
  -H "X-User-Id: ${U2}"
```

#### Отмена заявки отправителем

```bash
curl -i -X POST "${BASE_URL}/api/friend-requests/${REQUEST_ID}/cancel" \
  -H "X-User-Id: ${U1}"
```

#### Просмотр списка друзей

```bash
curl -i "${BASE_URL}/api/me/friends" \
  -H "X-User-Id: ${U1}"
```

#### Удаление дружбы

```bash
curl -i -X DELETE "${BASE_URL}/api/me/friends/${U2}" \
  -H "X-User-Id: ${U1}"
```

#### Просмотр текущего пользователя

```bash
curl -i "${BASE_URL}/me" \
  -H "X-User-Id: ${U1}"
```

#### Просмотр своих данных по ID

```bash
curl -i "${BASE_URL}/users/${U1}" \
  -H "X-User-Id: ${U1}"
```

### Правила и ошибки

Реферальный код состоит из 8 символов (`A-Z`, `0-9`), создаётся при регистрации и не меняется. Реферальная связь сохраняется после удаления дружбы.

Входящие заявки содержат только `pending`, исходящие — все статусы. Повторная отправка открытой заявки возвращает прежний ID. Принятие заявки и создание дружбы выполняются в одной транзакции.

Все ошибки возвращаются в формате:

```json
{"code":"LOGIN_ALREADY_EXISTS","message":"Логин уже занят"}
```

| HTTP | Причина |
|---|---|
| `400` | Некорректные JSON, UUID, логин, реферальный код или заявка самому себе |
| `401` | `X-User-Id` отсутствует или не содержит UUID |
| `403` | Попытка изменить чужую заявку или получить чужие данные |
| `404` | Пользователь, получатель или заявка не найдены |
| `409` | Логин занят, пользователи уже друзья, есть встречная заявка или решение по заявке уже изменено |

## Проверка Java-модуля

```bash
mvn clean test
```

Интеграционные тесты с PostgreSQL через Testcontainers запускаются на `verify`:

```bash
mvn verify
```

## Ключевые проверенные сценарии

Интеграционные тесты работают через HTTP API и настоящую PostgreSQL в Testcontainers.

| Сценарий | Тест |
|---|---|
| Просмотр дружбы с обеих сторон | `get_friends_when_friendship_exists_returns_friends_for_both_users` |
| Удаление дружбы из списков обоих пользователей | `delete_friend_when_friendship_exists_removes_friendship_for_both_users` |
| Безопасное повторное удаление дружбы | `delete_friend_when_repeated_keeps_friendship_absent` |
| Сохранение реферальной истории после удаления дружбы | `delete_friend_when_users_have_referral_relation_preserves_referral_history` |
| Получение собственного реферального кода | `get_referral_code_when_user_exists_returns_owned_code` |
| Получение пользователя, который пригласил текущего пользователя | `get_inviter_when_user_was_invited_returns_inviter_id` |
| Получение нескольких приглашённых пользователей и их количества | `get_referrals_when_user_invited_multiple_users_returns_items_and_total` |
| Пустой список приглашённых пользователей | `get_referrals_when_user_invited_nobody_returns_empty_list` |
| Запрет доступа к защищённым ресурсам без `X-User-Id` | `get_protected_resources_when_user_header_missing_returns_unauthorized` |
