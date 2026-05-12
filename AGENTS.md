# AGENTS.md

## Before Making Changes

- Read the plan in `restaurant-order-platform-plan.md` to understand the full scope and architecture.
- Check existing code structure before creating new files — avoid duplicating functionality.
- Run `./gradlew build` after any code change to verify compilation.

## Code Style

- Kotlin with DropWizard conventions. No Spring.
- Constructor injection only — no field injection or service locators.
- `val` over `var`. Data classes for models. Avoid nullable types unless the domain requires it.
- No wildcard imports. No `println` — use SLF4J logger.
- Keep classes under ~150 lines. Extract when growing beyond that.
- All public APIs (classes, functions, endpoints) must have KDoc comments.

## Database Rules

- Never modify existing migration files. Always create a new `V{N}__description.sql`.
- All queries must be scoped to a tenant (restaurant or location ID). No unscoped queries.
- Use JDBI `@Sql*` annotations on DAO interfaces. No raw JDBC, no Hibernate.

## Messaging Rules

- Every Pulsar message handler must be idempotent.
- Always deduplicate by `eventId` before processing.
- Never silently swallow errors — log and route to dead letter topic.
- Use `Shared` subscription type for consumers unless ordering is required (then `Key_Shared`).

## Testing Rules

- Every new public API endpoint needs a corresponding unit test.
- Integration tests must use Testcontainers — never depend on external running services.
- Don't mock the database in integration tests; use a real Postgres container.

## Commits

- Use conventional commit format: `feat:`, `fix:`, `test:`, `docs:`, `chore:`.
- One logical change per commit. Don't bundle unrelated changes.

## Do NOT

- Add Spring or Spring Boot dependencies.
- Use Hibernate or JPA.
- Create REST endpoints without request validation (`@Valid`, `@NotNull`).
- Commit code that doesn't compile.
- Add dependencies without specifying a version in `build.gradle.kts`.
