# Implementation Plan — `restaurant-order-platform`

A single Kotlin + DropWizard portfolio project that covers the majority of resume gaps across both Toast roles (Enterprise Tech Lead and Orders Cloud Sync).

---

## Gaps Addressed

| Gap | How |
|---|---|
| No DropWizard experience | Entire project built on DropWizard |
| No Pulsar / message queue experience | Order events consumed from Apache Pulsar |
| No feature rollout / monitoring experience | Feature flag module with percentage-based rollouts and metrics |
| Multi-tenant restaurant domain modeling | CRUD API for brands, locations, menus |
| Automated testing with Testcontainers | Integration tests for Postgres + Pulsar |
| Docker Compose | Full local stack: app + Postgres + Pulsar |
| Performance metrics / monitoring | DropWizard Metrics + custom counters |

## Gaps NOT Addressed (intentionally deprioritized)

- AWS (DynamoDB, Lambda) — can't demo meaningfully without real infra
- Sharded Postgres — too much complexity for marginal impact
- Android POS — separate platform, already have Android/Kotlin experience

---

## Architecture Overview

```
┌──────────────┐       ┌───────────┐       ┌──────────────────────┐
│  POS / Test  │──────▶│  Pulsar   │──────▶│  Order Sync Consumer │
│  Producer    │ order │           │       │  (DropWizard module) │
│  (script)    │ events│           │       │                      │
└──────────────┘       └───────────┘       └──────────┬───────────┘
                                                      │
                                                      ▼
┌──────────────────────────────────────────────────────────────────┐
│                    DropWizard Application                        │
│                                                                  │
│  ┌─────────────────┐  ┌──────────────┐  ┌─────────────────────┐ │
│  │ Restaurant API  │  │ Feature Flag │  │ Metrics / Health    │ │
│  │ (CRUD)          │  │ Service      │  │ Checks              │ │
│  └────────┬────────┘  └──────┬───────┘  └─────────────────────┘ │
│           │                  │                                   │
│           ▼                  ▼                                   │
│  ┌──────────────────────────────────────┐                        │
│  │           PostgreSQL (JDBI)          │                        │
│  └──────────────────────────────────────┘                        │
└──────────────────────────────────────────────────────────────────┘
```

---

## Project Structure

```
restaurant-order-platform/
├── docker-compose.yml
├── README.md
├── docs/
│   └── adr/
│       ├── 001-dropwizard-over-spring.md
│       ├── 002-jdbi-over-hibernate.md
│       └── 003-pulsar-message-design.md
├── src/
│   └── main/
│       ├── kotlin/com/codeprogression/rop/
│       │   ├── RestaurantOrderPlatformApp.kt        # DropWizard Application
│       │   ├── RestaurantOrderPlatformConfig.kt     # DropWizard Configuration
│       │   ├── api/
│       │   │   ├── RestaurantResource.kt            # /restaurants endpoints
│       │   │   ├── LocationResource.kt              # /restaurants/{id}/locations
│       │   │   ├── MenuResource.kt                  # /locations/{id}/menus
│       │   │   └── FeatureFlagResource.kt           # /features endpoints
│       │   ├── core/
│       │   │   ├── Restaurant.kt
│       │   │   ├── Location.kt
│       │   │   ├── Menu.kt
│       │   │   ├── MenuItem.kt
│       │   │   ├── Order.kt
│       │   │   ├── OrderEvent.kt
│       │   │   └── FeatureFlag.kt
│       │   ├── db/
│       │   │   ├── RestaurantDAO.kt
│       │   │   ├── LocationDAO.kt
│       │   │   ├── MenuDAO.kt
│       │   │   ├── OrderDAO.kt
│       │   │   └── FeatureFlagDAO.kt
│       │   ├── messaging/
│       │   │   ├── OrderEventConsumer.kt             # Pulsar consumer
│       │   │   ├── OrderEventProducer.kt             # For testing / simulation
│       │   │   └── OrderSyncProcessor.kt             # Dedup + idempotent write
│       │   ├── flags/
│       │   │   ├── FeatureFlagService.kt             # Evaluation + rollout logic
│       │   │   └── RolloutStrategy.kt                # Percentage-based rollout
│       │   └── health/
│       │       ├── PulsarHealthCheck.kt
│       │       └── DatabaseHealthCheck.kt
│       └── resources/
│           ├── config.yml                            # DropWizard config
│           └── migrations/                           # Flyway SQL migrations
│               ├── V1__create_restaurants.sql
│               ├── V2__create_locations_menus.sql
│               ├── V3__create_orders.sql
│               └── V4__create_feature_flags.sql
├── src/
│   └── test/
│       └── kotlin/com/codeprogression/rop/
│           ├── api/
│           │   ├── RestaurantResourceTest.kt
│           │   └── FeatureFlagResourceTest.kt
│           ├── messaging/
│           │   └── OrderSyncProcessorTest.kt
│           ├── flags/
│           │   └── FeatureFlagServiceTest.kt
│           └── integration/
│               ├── OrderSyncIntegrationTest.kt       # Testcontainers: Postgres + Pulsar
│               └── RestaurantApiIntegrationTest.kt   # Testcontainers: Postgres
├── scripts/
│   ├── generate-orders.kt                            # Simulate POS order events
│   └── load-test.sh                                  # Push N events, measure throughput
├── build.gradle.kts
└── settings.gradle.kts
```

---

## Implementation Phases

### Phase 1: Scaffold + Restaurant CRUD API (~2 hours)

1. Initialize Gradle project with Kotlin + DropWizard dependencies
2. Create `docker-compose.yml` with PostgreSQL and Pulsar
3. Write DropWizard `Application` and `Configuration` classes
4. Create Flyway migrations for `restaurants`, `locations`, `menus`, `menu_items` tables
5. Implement JDBI DAOs for each entity
6. Build REST resources with CRUD endpoints:
   - `POST/GET/PUT/DELETE /restaurants`
   - `POST/GET /restaurants/{id}/locations`
   - `POST/GET /locations/{id}/menus`
   - `POST/GET /menus/{id}/items`
7. Add request validation (`@Valid`, `@NotNull`) and error mappers
8. Verify with manual curl / httpie commands

**Multi-tenant design:** Restaurants are the top-level tenant. All queries are scoped by restaurant ID. A single API instance serves multiple restaurant brands.

### Phase 2: Order Event Processing via Pulsar (~2 hours)

1. Add Pulsar client dependency
2. Create Flyway migration for `orders` and `order_events` tables
3. Define `OrderEvent` message format (JSON):
   ```json
   {
     "eventId": "uuid",
     "orderId": "uuid",
     "locationId": "uuid",
     "type": "CREATE | UPDATE | CANCEL",
     "payload": { ... },
     "timestamp": "ISO-8601"
   }
   ```
4. Implement `OrderEventConsumer`:
   - Connects to Pulsar on app startup (managed lifecycle)
   - Subscribes to `persistent://public/default/order-events` topic
   - Uses `Shared` subscription type for horizontal scaling
   - Delegates to `OrderSyncProcessor`
5. Implement `OrderSyncProcessor`:
   - Deduplication: skip if `eventId` already processed (unique constraint on `order_events.event_id`)
   - Ordering: use event timestamp to discard stale updates
   - Idempotent writes: upsert order state in `orders` table
   - Increment DropWizard metrics counters (processed, duplicates, errors)
6. Configure dead letter topic via Pulsar's `deadLetterPolicy` (maxRedeliverCount=3)
7. Implement `OrderEventProducer` (used by test scripts only)
8. Add `PulsarHealthCheck`

### Phase 3: Feature Flag Service (~1.5 hours)

1. Create Flyway migration for `feature_flags` table:
   - `id`, `name`, `description`, `enabled`, `rollout_percentage`, `created_at`, `updated_at`
2. Implement `FeatureFlagDAO` with JDBI
3. Implement `FeatureFlagService`:
   - `evaluate(flagName, locationId) -> Boolean` — hash locationId against rollout percentage for deterministic, consistent assignment
   - Track evaluation counts via DropWizard metrics (total evaluations, enabled count, disabled count per flag)
4. Implement `FeatureFlagResource`:
   - `POST /features` — create a flag
   - `GET /features` — list all flags
   - `PUT /features/{name}` — update rollout percentage
   - `GET /features/{name}/evaluate?locationId={id}` — evaluate for a location
5. Unit test rollout distribution (e.g., 30% rollout should enable ~30% of a set of location IDs)

### Testing Approach (continuous, not a separate phase)

Unit tests are written alongside each feature to prove the design as it's built:
- `OrderSyncProcessorTest` — dedup logic, status mapping, error handling, metrics (done)
- `RestaurantResourceTest`, `LocationResourceTest`, `MenuResourceTest`, `MenuItemResourceTest` — HTTP status codes, validation, CRUD behavior via DropWizard's `ResourceExtension` (done)
- `FeatureFlagServiceTest` — rollout percentage boundaries (0%, 50%, 100%), deterministic hashing (with Phase 3)
- `GenerateOrders` smoke-test script — publishes sample events to local Pulsar (done)

### Phase 4: Integration Testing (~1.5 hours)

1. Integration tests with Testcontainers:
   - `RestaurantApiIntegrationTest` — spin up Postgres, run migrations, test full CRUD lifecycle
   - `OrderSyncIntegrationTest` — spin up Postgres + Pulsar, publish events, verify order state in DB, verify dedup, verify dead letter topic
2. Use JUnit 5 with `@Testcontainers` annotation

### Phase 5: Load Testing (~30 min)

1. Enhance `GenerateOrders` with configurable:
   - Number of locations
   - Events per second
   - Percentage of duplicate events (to exercise dedup)
2. `load-test.sh` — runs the generator, waits, queries metrics endpoint, prints summary:
   - Events processed, duplicates skipped, errors, throughput (events/sec)

### Phase 6: Documentation + Polish (~1 hour)

1. **README.md:**
   - Project overview and motivation
   - Architecture diagram (the ASCII one above, or a Mermaid diagram)
   - Tech stack with versions
   - Quick start: `docker-compose up` one-liner
   - API examples with curl
   - How to run tests
   - Design decisions summary (link to ADRs)
2. **ADRs** (short, 1-page each):
   - `001-dropwizard-over-spring.md` — why DropWizard (lightweight, matches Toast's stack, built-in metrics)
   - `002-jdbi-over-hibernate.md` — why JDBI (explicit SQL, better fit with DropWizard, simpler than Hibernate)
   - `003-pulsar-message-design.md` — idempotency keys, ordering guarantees, dead letter topic strategy, subscription types
3. Conventional commits throughout (e.g., `feat: add restaurant CRUD endpoints`)
4. Pin repo on GitHub profile

---

## Total Estimated Time: ~8–9 hours

Realistically a weekend project. With AI-assisted development (Cursor), this could compress to 5–6 hours.

---

## Dependencies (build.gradle.kts)

| Dependency | Purpose |
|---|---|
| `io.dropwizard:dropwizard-core` | Web framework |
| `io.dropwizard:dropwizard-jdbi3` | Database access |
| `io.dropwizard:dropwizard-migrations` | Flyway integration |
| `org.postgresql:postgresql` | Postgres JDBC driver |
| `org.apache.pulsar:pulsar-client` | Pulsar client |
| `com.fasterxml.jackson.module:jackson-module-kotlin` | Kotlin JSON support |
| `org.junit.jupiter:junit-jupiter` | Testing |
| `org.mockito.kotlin:mockito-kotlin` | Mocking |
| `org.testcontainers:postgresql` | Integration test Postgres |
| `org.testcontainers:pulsar` | Integration test Pulsar |
| `org.testcontainers:junit-jupiter` | Testcontainers JUnit 5 |

---

## Docker Compose Services

| Service | Image | Ports |
|---|---|---|
| `app` | Built from Dockerfile | 8080 (API), 8081 (admin/metrics) |
| `postgres` | `postgres:16` | 5432 |
| `pulsar` | `apachepulsar/pulsar:4.0.4` | 6650 (binary), 18080 (admin API) |
