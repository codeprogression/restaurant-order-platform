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
src/main/kotlin/com/codeprogression/rop/
├── RestaurantOrderPlatformApp.kt    # DropWizard Application entry point
├── RestaurantOrderPlatformConfig.kt # DropWizard Configuration
├── api/          # JAX-RS resource classes (REST endpoints)
├── core/         # Domain model classes
├── db/           # JDBI DAO interfaces
├── messaging/    # Pulsar consumer, producer, and sync processor
├── flags/        # Feature flag evaluation and rollout logic
└── health/       # DropWizard health checks

src/main/resources/
├── config.yml           # DropWizard runtime config
└── migrations/          # Flyway SQL migration files (V1__, V2__, etc.)

src/test/kotlin/com/codeprogression/rop/
├── api/            # Resource unit tests (DropWizard ResourceExtension)
├── messaging/      # OrderSyncProcessor unit tests
├── flags/          # FeatureFlagService unit tests
└── integration/    # Testcontainers integration tests
```

## Build & Run

```bash
# Build
./gradlew build

# Run locally (requires Postgres + Pulsar via Docker Compose)
docker-compose up -d postgres pulsar
./gradlew run --args="server src/main/resources/config.yml"

# Full stack
docker-compose up

# Run tests
./gradlew test
```

## Coding Conventions

- Use Kotlin idioms: data classes for models, `val` over `var`, null safety, extension functions where appropriate.
- Follow DropWizard patterns: resources are JAX-RS annotated, DAOs use JDBI `@Sql*` annotations, health checks extend `HealthCheck`.
- Keep classes focused and small. One resource per API domain (restaurants, locations, menus, features).
- Use constructor injection for dependencies.

## Database

- All schema changes go through Flyway migrations in `src/main/resources/migrations/`.
- Migration files are named `V{N}__{description}.sql` (double underscore).
- Use JDBI3 for data access — write explicit SQL, no ORM magic.
- Multi-tenant: queries should always scope by restaurant/location ID.

## Messaging

- Pulsar consumer runs as a DropWizard managed lifecycle object.
- Order events use JSON serialization with Jackson.
- Subscribes to `persistent://public/default/order-events` topic with `Shared` subscription.
- Deduplication via unique `eventId` constraint in the database.
- Failed messages route to a dead letter topic via Pulsar's `deadLetterPolicy`.

## Testing

- Unit tests use JUnit 5 and Mockito-Kotlin.
- Integration tests use Testcontainers for Postgres and Pulsar.
- Resource tests use DropWizard's `ResourceExtension` for in-process testing.
- Test class names end with `Test` (unit) or `IntegrationTest` (integration).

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
