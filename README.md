# restaurant-order-platform

## Project Overview

Kotlin + DropWizard REST platform for multi-tenant restaurant order management. Features include CRUD APIs for restaurants/locations/menus, Pulsar-based order event processing, a feature flag service with percentage-based rollouts, and DropWizard Metrics integration.

## Tech Stack

- **Language:** Kotlin (JVM)
- **Framework:** DropWizard
- **Database:** PostgreSQL via JDBI3
- **Migrations:** Flyway
- **Messaging:** Apache Pulsar
- **Build:** Gradle (Kotlin DSL)
- **Testing:** JUnit 5, Mockito-Kotlin, Testcontainers
- **Containerization:** Docker Compose

## Project Structure

```
app/src/main/kotlin/com/codeprogression/rop/
├── RestaurantOrderPlatformApp.kt    # DropWizard Application entry point
├── RestaurantOrderPlatformConfig.kt # DropWizard Configuration
├── config/       # PulsarConfig and other config classes
├── api/          # JAX-RS resource classes (REST endpoints)
├── core/         # Domain model classes
├── db/           # JDBI DAO interfaces
├── messaging/    # Pulsar consumer, producer, and sync processor
├── health/       # DropWizard health checks
└── scripts/      # GenerateOrders smoke-test script

app/src/main/resources/
├── config.yml           # DropWizard runtime config
└── migrations/          # Flyway SQL migration files (V1__, V2__, etc.)

app/src/test/kotlin/com/codeprogression/rop/
├── api/            # Resource unit tests (DropWizard ResourceExtension)
└── messaging/      # OrderSyncProcessor unit tests
```

## Prerequisites

- JDK 17+
- Docker & Docker Compose
- PostgreSQL client tools (`brew install libpq`, then `export PATH="/opt/homebrew/opt/libpq/bin:$PATH"`)

## Build & Run

```bash
# Build and run tests
./gradlew build

# Start infrastructure (Postgres + Pulsar)
docker compose up -d

# Start the application (API on :8080, admin on :8081)
./gradlew run --args="server src/main/resources/config.yml"

# Run the smoke-test script (publishes sample order events to Pulsar)
# Requires a valid locationId — create a restaurant + location first via the API
curl -s -X POST http://localhost:8080/restaurants \
  -H "Content-Type: application/json" -d '{"name":"Test Diner"}'
# Use the returned restaurant ID to create a location:
curl -s -X POST http://localhost:8080/restaurants/{restaurantId}/locations \
  -H "Content-Type: application/json" -d '{"name":"Main St","address":"123 Main St"}'
# Then run the script with the returned location ID:
# Each run generates fresh UUIDs, so orders accumulate across runs.
# Reuse the same locationId on subsequent runs.
./gradlew app:generateOrders --args="{locationId}"

# Verify orders in the database
PGPASSWORD=rop psql -h localhost -U rop -d restaurant_order_platform \
  -c "SELECT id, status, total_cents FROM orders ORDER BY created_at"

# Run unit tests only
./gradlew test
```

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| GET/POST | `/restaurants` | List / create restaurants |
| GET/PUT/DELETE | `/restaurants/{id}` | Get / update / delete a restaurant |
| GET/POST | `/restaurants/{restaurantId}/locations` | List / create locations |
| GET/PUT/DELETE | `/restaurants/{restaurantId}/locations/{id}` | Get / update / delete a location |
| GET/POST | `/locations/{locationId}/menus` | List / create menus |
| GET/PUT/DELETE | `/locations/{locationId}/menus/{id}` | Get / update / delete a menu |
| GET/POST | `/menus/{menuId}/items` | List / create menu items |
| GET/PUT/DELETE | `/menus/{menuId}/items/{id}` | Get / update / delete a menu item |

Admin endpoints on port 8081: `/healthcheck`, `/metrics`

## Coding Conventions

- Use Kotlin idioms: data classes for models, `val` over `var`, null safety, extension functions where appropriate.
- Follow DropWizard patterns: resources are JAX-RS annotated, DAOs use JDBI `@Sql*` annotations, health checks extend `HealthCheck`.
- Keep classes focused and small. One resource per API domain (restaurants, locations, menus, features).
- Use constructor injection for dependencies.

## Database

- All schema changes go through Flyway migrations in `app/src/main/resources/migrations/`.
- Migration files are named `V{N}__{description}.sql` (double underscore).
- Migrations run automatically on app startup via Flyway.
- Use JDBI3 for data access — write explicit SQL, no ORM magic.
- Multi-tenant: queries should always scope by restaurant/location ID.
- Connection: `PGPASSWORD=rop psql -h localhost -U rop -d restaurant_order_platform`

## Messaging

- Pulsar consumer runs as a DropWizard managed lifecycle object (`OrderEventConsumer`).
- Order events use JSON serialization with Jackson.
- Subscribes to `persistent://public/default/order-events` topic with `Shared` subscription.
- Deduplication via unique `eventId` constraint in the `order_events` table.
- Failed messages route to a dead letter topic (`order-events-dlq`) after 3 retries.
- Idempotent upsert into `orders` table via PostgreSQL `ON CONFLICT`.
- Metrics counters: `order-events.processed`, `order-events.duplicates`, `order-events.errors` (visible at `:8081/metrics`).

## Testing

- Unit tests use JUnit 5 and Mockito-Kotlin, written alongside features.
- Resource tests use DropWizard's `ResourceExtension` for in-process HTTP testing.
- Integration tests (planned) will use Testcontainers for Postgres and Pulsar.
- Test class names end with `Test` (unit) or `IntegrationTest` (integration).
- `ResourceExtension` requires `@ExtendWith(DropwizardExtensionsSupport::class)` and `.setMapper(jacksonObjectMapper().findAndRegisterModules())` for Kotlin data class support.

## Commit Style

Use conventional commits:
- `feat: add restaurant CRUD endpoints`
- `fix: handle duplicate order events`
- `test: add integration test for order sync`
- `docs: add ADR for JDBI choice`
- `chore: update dependencies`

## Key Design Decisions

- **JDBI over Hibernate** — explicit SQL, simpler mental model, aligns with DropWizard idioms.
- **DropWizard over Spring** — lightweight, built-in metrics and health checks, matches target company stack.
- **Deterministic feature flag evaluation** — hash(locationId + flagName) mod 100 vs rollout percentage for consistent assignment without storing per-entity state.
