# Price Service

Сервис раз в заданный интервал получает среднюю цену торговой пары от Binance, сохраняет её в PostgreSQL и отдаёт через REST API.

## Как запустить

Нужен Docker.

```
cp .env.example .env
docker compose up -d --build
```

Сервис доступен на `http://localhost:8080`. Первая цена сохраняется сразу после старта, дальше раз в `BINANCE_POLL_INTERVAL`.

Остановка: `docker compose down` (с флагом `-v` данные тоже удаляются).

## Как вызвать эндпоинты

Даты передаются в формате ISO-8601 в UTC, например `2026-12-10T00:00:00Z`. Обе границы периода включаются.

**Последняя цена**

```
GET http://localhost:8080/api/v1/prices/latest
```

**Средняя цена за период**

```
GET http://localhost:8080/api/v1/prices/average?from=2026-12-10T00:00:00Z&to=2026-12-10T23:59:59Z
```

**Записи за период с пагинацией** (`page` с 0, по умолчанию 0; `size` от 1 до 100, по умолчанию 20)

```
GET http://localhost:8080/api/v1/prices?from=2026-12-10T00:00:00Z&to=2026-12-10T23:59:59Z&page=0&size=20
```

**Тренд за период**

```
GET http://localhost:8080/api/v1/prices/trend?from=2026-12-10T00:00:00Z&to=2026-12-10T23:59:59Z
```

Значения `trend`: `UPWARD` (последняя цена периода выше первой), `DOWNWARD` (ниже), `FLAT` (равна).

Ошибки: `400`, если `from` позже `to`, не хватает параметра или он неверного формата; `404`, если за период нет данных.

## Rate limits Binance

Запрос `GET /api/v3/avgPrice` стоит 2 единицы веса. Лимит Binance по умолчанию 6000 единиц в минуту на IP-адрес.

При интервале по умолчанию `PT30S` сервис делает 2 запроса в минуту и тратит 4 единицы, то есть менее процента лимита.

## Переменные окружения

Задаются в файле `.env` (шаблон в `.env.example`).

| Переменная                | Описание | Значение в шаблоне        |
|---------------------------|--|---------------------------|
| `DB_HOST`                 | Хост БД (в Docker это имя сервиса) | `postgres`                |
| `DB_PORT`                 | Порт БД | `5432`                    |
| `DB_NAME`                 | Имя базы данных | `prices_db`               |
| `DB_USERNAME`             | Пользователь БД | `postgres`                |
| `DB_PASSWORD`             | Пароль БД | `change`                  |
| `BINANCE_BASE_URL`        | Адрес API Binance | `https://api.binance.com` |
| `BINANCE_SYMBOL`          | Торговая пара | `BNBUSDT`                 |
| `BINANCE_POLL_INTERVAL`   | Интервал опроса, ISO-8601 | `PT30S`                   |
| `BINANCE_CONNECT_TIMEOUT` | Таймаут подключения к Binance | `PT2S`                    |
| `BINANCE_READ_TIMEOUT`    | Таймаут ожидания ответа Binance | `PT5S`                    |