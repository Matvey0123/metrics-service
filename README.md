# Metrics Service

REST-сервис для приема и агрегации метрик:
- `POST /auth` — выдача JWT по `clientID`;
- `POST /metrics` — сохранение метрики (`timestamp`, `value > 0`, `payload`);
- `GET /metrics` — статистика по диапазону (`count`, `avg`, `min`, `max`).

## Архитектура решения

- **Contract-first**: API описан в `openapi/openapi.yml`.
- Контроллерные интерфейсы и DTO **генерируются автоматически** через `openapi-generator-maven-plugin` на фазе `generate-sources`.
- Реализации API находятся в:
  - `src/main/java/com/mtp/metrics/controller/AuthController.java`
  - `src/main/java/com/mtp/metrics/controller/MetricsController.java`
- Сервисный слой:
  - `MetricsService` — бизнес-логика сохранения и агрегации;
  - `RateLimitingFilter`, `PostMetricsRateLimiter`, `GetMetricsRateLimiter` — правила ограничения запросов;
  - `JwtService` — выпуск/проверка JWT.

## Работа с датами и часовыми поясами

- На API принимаются ISO 8601 datetime с timezone (`OffsetDateTime`).
- В БД данные хранятся как `timestamptz` и приводятся к UTC.
- Для агрегации диапазон из `from/to` переводится в `Instant`.

## Реализация rate limiting

- `POST /metrics`:
  - 10 RPS на клиента;
  - 1000 RPS глобально.
- `GET /metrics`:
  - 10 RPS на клиента.
- Реализовано через `Bucket4j` в `RateLimitingFilter`; per-client корзины хранятся в in-memory кэше **Caffeine** (политика **Window TinyLFU** — учёт частоты обращений, вытеснение наименее используемых ключей при заполнении кэша), параметр `metrics.rate-limit.per-client-buckets-max-size`.
- При превышении возвращается `429 Too Many Requests`.

## Выбор БД

- PostgreSQL:
  - надежная транзакционность;
  - `jsonb` для хранения `payload`;
  - SQL-агрегации `count/avg/min/max` прямо в БД;
  - индекс по `timestamp`.

## Масштабирование

- Горизонтальное масштабирование приложения за счет stateless JWT.
- Для production rate limiting может быть вынесен в Redis-backed bucket storage.
- Возможно партиционирование таблицы метрик по времени при росте объемов.

## Требования

- **JDK 17+** (Spring Boot 3; для сборки укажите нужный JDK в `JAVA_HOME`, например `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` на macOS)
- Maven 3.8+
- Docker / Docker Compose

## Локальный запуск

1. Запустить БД:
   ```bash
   docker compose up -d postgres
   ```
2. Запустить приложение:
   ```bash
   mvn spring-boot:run
   ```
3. Дать нагрузку (остановить через Ctrl+C), описание работы и вывода нагрузочного скрипта находится в `send-requests-multiclient.md`:
   ```bash
   bash requests/send-requests-multiclient.sh
   ```

Приложение стартует на `http://localhost:8080`.

### Запуск через Docker Compose (сборка образа + БД + приложение)

Из корня репозитория:

```bash
docker compose up --build -d
```

Сервис `app` собирается из `Dockerfile` (`mvn package` внутри образа Maven), ждёт готовности `postgres` по `healthcheck`, подключается к БД по имени сервиса `postgres`. Параметры JWT (`JWT_ISSUER`, `JWT_SECRET`, `JWT_TTL_SECONDS`) задаются в `docker-compose.yml` в секции `app.environment`. API: `http://localhost:8080`.

Остановка:

```bash
docker compose down
```

Только PostgreSQL (без приложения в контейнере):

```bash
docker compose up -d postgres
```

