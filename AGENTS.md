# AGENTS.md

Guidelines for AI coding agents working in this repository.

## Project overview

Plantduino server: Micronaut 5 backend (Java 25, Maven, Micronaut Data/JDBC, Flyway, PostgreSQL) for monitoring plants with Arduino sensor devices (telemetry readings, charts per plant). Base package: `pl.baran`.

The frontend lives in a separate repository (`plantduino-app`).

## Commands

- Start DB: `docker compose up -d` (Postgres 17 on `localhost:5432`, db/user `plantduino`)
- Run: `./mvnw mn:run`
- Test: `./mvnw test`

Run the relevant tests before finishing a change.

## Architecture (`pl.baran`)

- `controller/` – HTTP endpoints only; request/response DTOs in `controller/dto/req` and `controller/dto/res`.
- `service/` – business logic. Chart reading matching strategies live in `service/chart/`.
- `repository/` – Micronaut Data repositories.
- `domain/entity` – persistence entities; `domain/dto` – internal DTOs; `domain/shared` – shared enums such as `SensorType`.
- `exception/` – `NotFoundException`, `BadRequesException` and `ApiExceptionHandlers` map errors to HTTP responses; reuse them instead of returning ad-hoc errors.
- `seed/DataSeeder` – dev seed data.

## Conventions

- Keep the layering controller -> service -> repository; controllers must not access repositories directly.
- Entities hold only foreign keys (ids), not joined relations, to avoid unnecessary joins.
- Never expose entities in API responses; map to response DTOs.
- Schema changes go only through new Flyway migrations in `src/main/resources/db/migration` (`V<N>__description.sql`). Never edit an already applied migration.
- Security is currently disabled (`micronaut.security.enabled=false`); do not commit real secrets, use environment variables.

## Testing

- JUnit tests mirror the main package structure under `src/test/java`.
- Tests named `*H2Test` run against H2; Postgres-specific behavior is tested separately (`PostgresReadingStreamingTest`). Test config is in `src/test/resources/application-test.properties`.
- Add or update tests for any service/controller change.

## Code style rules

1. **No classic index-based `for` loops.**
   - Don't write `for (int i = 0; i < n; i++)`.
   - Iterate with a for-each loop or the Stream API.
   - Good: `readings.stream().filter(Reading::isValid).toList()`
   - Bad: `for (int i = 0; i < readings.size(); i++) { ... readings.get(i) ... }`
2. **No index logic or index arithmetic.**
   - Don't compute positions such as `list.get(i + 1)`, `array[length - 1]` or `i * step`.
   - Use iterators, `getFirst()`/`getLast()` or `findFirst()`.
   - If neighbouring elements are needed, put that logic in a well-named helper method instead of inlining index math.
3. **No magic numbers.**
   - Extract every meaningful literal into a `private static final` constant whose name describes its purpose.
   - Example: `SENSOR_READING_INTERVAL_SECONDS` instead of `300`.
   - `0`, `1` and `-1` are acceptable only when their meaning is obvious (emptiness or identity checks).
4. **Never use single-letter names.**
   - This covers variables, parameters, lambda parameters and catch variables (`i`, `e`, `x`, `r`, `s`).
   - Use descriptive names: `reading`, `sensor`, `error`, `plant`.
   - Lambdas too: `sensors.forEach(sensor -> ...)`, not `sensors.forEach(s -> ...)`.

## General rules

- Make small, focused changes; don't refactor unrelated code.
- When changing an API, note that the frontend models/services in `plantduino-app` must be updated to match.
- Never edit generated or vendored directories: `target/`, `.idea/`.
- Don't commit secrets or credentials.
- Comment only code that needs clarification.
