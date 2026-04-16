# Earthquake API

A Spring Boot service that fetches recent earthquake events from the USGS public feed, filters them by magnitude, and exposes them through a REST API.

## Tech Stack

- Java 21
- Spring Boot 3.3.5
- Spring Data JPA / Hibernate
- PostgreSQL (production) / H2 (tests)
- Flyway for database migrations
- Gradle
- springdoc-openapi for API docs
- React 18 + Vite 5
- Bootstrap 5 + Leaflet

## Project Structure

```text
src/main/java/com/risto/earthquake
|-- controller/    REST endpoints
|-- service/       Business logic and scheduled refresh
|-- repository/    Spring Data JPA repositories
|-- entity/        JPA entities
|-- dto/           Request, response, and external API DTOs
|-- client/        USGS HTTP client
|-- mapper/        Entity and DTO conversions
|-- exception/     Custom exceptions and global handler
`-- config/        Bean configuration
```

## Prerequisites

- Java 21
- PostgreSQL 13+
- Node.js 20+ (tested with Node.js 24.11.1)
- npm 10+ (tested with npm 11.6.2)
- Gradle wrapper is included, so no separate Gradle install is needed

## Database Setup

Create the database and user locally:

```sql
CREATE DATABASE earthquake_db;
CREATE USER earthquake_user WITH PASSWORD 'earthquake_pass';
GRANT ALL PRIVILEGES ON DATABASE earthquake_db TO earthquake_user;
```

Flyway will create the schema automatically on first startup using the migration in `src/main/resources/db/migration`.

### Option A: Local PostgreSQL

Use your local PostgreSQL server and create:

- Database: `earthquake_db`
- User: `earthquake_user`
- Password: `earthquake_pass`

### Option B: Docker PostgreSQL

Start PostgreSQL from `docker-compose.yaml`:

```bash
docker compose up -d
docker compose ps
```

This project maps Postgres to `localhost:5432` and uses:

- Database: `earthquake_db`
- User: `earthquake_user`
- Password: `earthquake_pass`

Stop the container when needed:

```bash
docker compose down
```

## Running the Application

### Backend only

Run backend with the `dev` profile so datasource settings from `application-dev.yml` are used.

PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE="dev"; ./gradlew.bat bootRun
```

macOS/Linux:

```bash
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
```

The API starts on `http://localhost:8080`.

Swagger UI: `http://localhost:8080/swagger-ui.html`

### Frontend (React) development mode

Run backend and frontend in separate terminals:

```bash
# terminal 1
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun

# terminal 2
cd frontend
npm install
npm run dev
```

Frontend dev server: `http://localhost:5173` (proxied to backend `/api`).

### Build React frontend into Spring Boot static files

```bash
cd frontend
npm install
npm run build
cd ..
./gradlew bootRun
```

After build, Spring Boot serves the frontend at `http://localhost:8080/`.

## Running the Tests

```bash
./gradlew test
```

Tests run against an in-memory H2 database and mock the USGS client, so no external network calls are required.

### Test Coverage 

- Unit tests:
  - `src/test/java/com/risto/earthquake/client/UsgsEarthquakeClientTest.java` (client success/null-body/exception-wrapping behavior)
  - `src/test/java/com/risto/earthquake/service/EarthquakeServiceUnitTest.java` (service logic with Mockito, no Spring context)
  - `src/test/java/com/risto/earthquake/mapper/EarthquakeMapperTest.java` (mapper field/null-handling behavior)
- Integration tests:
  - `src/test/java/com/risto/earthquake/service/EarthquakeServiceIntegrationTest.java` (`@SpringBootTest` + H2 for service layer flow)
- Web slice tests:
  - `src/test/java/com/risto/earthquake/controller/EarthquakeControllerTest.java` (`@WebMvcTest` for endpoint behavior and exception mapping)

## API Endpoints

| Method | Path                              | Description                                            |
|--------|-----------------------------------|--------------------------------------------------------|
| GET    | `/api/v1/earthquakes`             | List stored earthquakes, most recent first             |
| GET    | `/api/v1/earthquakes?after={ISO}` | List earthquakes after the given ISO 8601 instant      |
| POST   | `/api/v1/earthquakes/refresh`     | Fetch the latest USGS data, wipe and reload the store  |
| DELETE | `/api/v1/earthquakes/{id}`        | Delete a specific earthquake                           |

### Example

```bash
curl -X POST http://localhost:8080/api/v1/earthquakes/refresh
curl http://localhost:8080/api/v1/earthquakes
curl "http://localhost:8080/api/v1/earthquakes?after=2024-01-01T00:00:00Z"
curl -X DELETE http://localhost:8080/api/v1/earthquakes/1
```

## How It Works

1. A scheduled task runs every hour and calls `EarthquakeService.refreshEarthquakes()`.
2. The service fetches GeoJSON from the USGS hourly feed via `UsgsEarthquakeClient`.
3. Features with missing or invalid required fields are skipped with a warning log, never breaking the batch.
4. Remaining features are filtered by magnitude (default threshold: greater than 2.0, configurable).
5. The existing `earthquakes` table is wiped, and the filtered set is saved in a single transaction.
6. If the USGS call fails, an `EarthquakeFetchException` is thrown. The transaction rolls back, so existing data is preserved.

## Configuration

All tunables live in `src/main/resources/application.yml`:

| Property                           | Default            | Description                            |
|------------------------------------|--------------------|----------------------------------------|
| `usgs.feed-url`                    | USGS all_hour feed | External GeoJSON source                |
| `usgs.connect-timeout-ms`          | 5000               | HTTP connect timeout                   |
| `usgs.read-timeout-ms`             | 10000              | HTTP read timeout                      |
| `earthquake.magnitude-threshold`   | 2.0                | Minimum magnitude (exclusive)          |
| `earthquake.scheduler.enabled`     | true               | Toggle the scheduled refresh           |
| `earthquake.scheduler.interval-ms` | 3600000            | Refresh interval in milliseconds       |

## Error Handling

A `@RestControllerAdvice` (`GlobalExceptionHandler`) translates exceptions into a consistent JSON error shape:

```json
{
  "timestamp": "2026-04-14T12:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Earthquake not found with id: 99",
  "path": "/api/v1/earthquakes/99"
}
```

- `EarthquakeNotFoundException` -> 404
- `EarthquakeFetchException` (USGS unreachable) -> 503
- Validation or type mismatch -> 400
- Anything else -> 500, logged with full stack trace

## Assumptions

- The USGS all_hour feed is the only source. No redundancy or fallback.
- The magnitude threshold is exclusive (the spec says "greater than 2.0").
- Wipe-and-reload is the dedup strategy, as requested in the spec.
- All timestamps are stored and returned in UTC.
- The scheduler is enabled by default but can be turned off via config, which is useful in tests and local experimentation.

## Optional Improvements Implemented

- Scheduled hourly refresh via `@Scheduled`, disableable via property
- Flyway migration for schema management
- OpenAPI / Swagger UI via springdoc
- Global exception handler with consistent error DTO
- Explicit database exception mapping (`DataAccessException`): transient -> `503`, non-transient -> `500`
- Configurable USGS URL and timeouts
- Controller slice tests in addition to the required service integration tests
- Additional controller exception-path tests (`EarthquakeFetchException -> 503`, invalid `after` -> `400`, generic fallback -> `500`)
- Added pure unit test suites for client, service, and mapper layers
- `BigDecimal` magnitude and `Instant` time for correct types
