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

```bash
docker run --rm referral-service
```

Чтобы также удалить данные PostgreSQL:

```bash
docker compose down -v
```
