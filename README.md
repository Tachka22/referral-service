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
