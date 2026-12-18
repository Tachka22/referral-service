# Запуск проекта

## Требования

- Java 17
- Maven 3.9+
- Docker с Docker Compose

## Запуск PostgreSQL и применение миграций

Если база уже запускалась со старым `db/schema.sql`, один раз удалите старый локальный volume:

```bash
docker compose down -v
```

```bash
docker compose up -d
```

Flyway автоматически применит все ещё не выполненные миграции из `db/migration`.

Параметры подключения:

```text
URL:      jdbc:postgresql://localhost:5432/referral
Database: referral
User:     referral
Password: referral
```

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

## Регистрация пользователей

Регистрация не требует заголовка `X-User-Id`. Реферальный код состоит из 8 символов (`A-Z`, `0-9`), генерируется при регистрации и далее не меняется.

### Регистрация без приглашения

```bash
curl -i -X POST http://localhost:8080/api/register \
  -H "Content-Type: application/json" \
  -d '{"login":"user6"}'
```

Ответ `200 OK`:

```json
{"id":"<uuid>","referralCode":"<CODE>","invitedById":null}
```

### Регистрация по коду из ссылки (`?ref=`)

```bash
curl -i -X POST "http://localhost:8080/api/register/join?ref=DEMO0001" \
  -H "Content-Type: application/json" \
  -d '{"login":"user6"}'
```

Ответ `200 OK`:

```json
{"id":"<uuid>","referralCode":"<NEW_CODE>","invitedById":"00000000-0000-0000-0000-000000000001"}
```

### Регистрация по коду, введённому вручную (JSON)

```bash
curl -i -X POST http://localhost:8080/api/register/join \
  -H "Content-Type: application/json" \
  -d '{"login":"user7","referralCode":"DEMO0001"}'
```

Ответ `200 OK` — тот же формат, `invitedById` содержит ID владельца кода.

### Ошибки

Все ошибки возвращаются в едином формате:

```json
{"code":"LOGIN_ALREADY_EXISTS","message":"Логин уже занят"}
```

| Код HTTP | `code` | Причина |
|---|---|---|
| 400 | `LOGIN_REQUIRED` | не указан логин |
| 400 | `REFERRAL_CODE_REQUIRED` | не указан реферальный код для `/api/register/join` |
| 400 | `UNKNOWN_REFERRAL_CODE` | реферальный код не существует; пользователь не создаётся |
| 400 | `INVALID_REQUEST` | пустое тело или некорректный JSON |
| 409 | `LOGIN_ALREADY_EXISTS` | логин уже занят |

Пользователь и реферальная связь (`invited_by_id`) сохраняются одной операцией в транзакции: при ошибке новый пользователь не создаётся.

## Заявки в друзья

Для всех методов нужен заголовок `X-User-Id` существующего пользователя.

| Метод | Путь | Описание | Тело запроса | Ответ 200 |
|---|---|---|---|---|
| POST | `/api/friend-requests` | Отправить заявку в друзья указанному пользователю | `{"recipientId":"<uuid>"}` | `{"id":"<uuid>","status":"pending"}` |
| GET | `/api/me/friend-requests/incoming` | Получить свои входящие заявки, ожидающие решения | Не требуется | `[{"id":"<uuid>","senderId":"<uuid>","status":"pending"}]` |
| GET | `/api/me/friend-requests/outgoing` | Получить свои отправленные заявки со всеми статусами | Не требуется | `[{"id":"<uuid>","recipientId":"<uuid>","status":"pending"}]` |

Входящие заявки содержат только заявки в адрес пользователя со статусом `pending`, исходящие - собственные заявки другим пользователям с любым из статусов
(`pending`, `accepted`, `rejected`, `cancelled`). Пустой список возвращается как `[]`.
Повторная отправка открытой заявки приводит к возврату ответа с кодом 200 и прежним ID. После отклонения можно отправить новую заявку.

Ошибки: 400 - некорректный запрос или заявка самому себе; 401 - заголовок X-User-Id отсутствует, пустой, содержит некорректный UUID или пользователя с таким ID нет в базе;
404 - получатель не найден; 409 - уже есть встречная открытая заявка или пользователи уже друзья.
Формат ошибки: `{"code":"RECIPIENT_NOT_FOUND","message":"Получатель не найден"}`.

### Изменение статуса заявки

| Метод | Путь | Кто выполняет | Поведение |
|---|---|---|---|
| POST | `/api/friend-requests/{requestId}/accept` | получатель | `pending` → `accepted` и создание дружбы |
| POST | `/api/friend-requests/{requestId}/reject` | получатель | `pending` → `rejected` |
| POST | `/api/friend-requests/{requestId}/cancel` | отправитель | `pending` → `cancelled` |

Принятие заявки и создание дружбы выполняются в одной транзакции. Повторное принятие уже принятой заявки или повторное отклонение уже отклонённой заявки возвращает `200`. Попытка изменить принятое решение возвращает `409`. Повторное принятие старой заявки не восстанавливает дружбу, если её удалили.

## Добавление новой миграции

Создайте следующий файл в `db/migration`, не изменяя уже применённые миграции:

```text
V2__short_change_description.sql
```

Примените изменения:

```bash
docker compose run --rm migrate
```

## Проверка Java-модуля

```bash
mvn clean test
```

Интеграционные тесты с PostgreSQL через Testcontainers запускаются на `verify` (нужен запущенный Docker):

```bash
mvn verify
```

```bash
docker run --rm referral-service
```

Чтобы также удалить данные PostgreSQL:

```bash
docker compose down -v
```
