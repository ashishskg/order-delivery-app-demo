# Coding Standards

## Language and Runtime

- **Java 21** (LTS); use current Spring Boot 3.2+ (or 4.x when GA).
- Prefer **records** for DTOs and immutable data.
- Use **var** only where it improves readability (e.g. long generic types).

## Project Structure

- Each service is a Maven module under `services/`.
- Package by feature where practical: `com.example.auth.web`, `com.example.auth.service`, `com.example.auth.repository`.
- Keep controllers thin; business logic in `@Service` classes.

## Naming

- **Classes**: PascalCase. Controllers: `*Controller`; DTOs: `*Request`, `*Response`; entities: noun.
- **Methods**: camelCase; verbs for actions (`createOrder`, `findById`).
- **Constants**: UPPER_SNAKE_CASE.

## API and DTOs

- REST: plural nouns for resources (`/api/v1/orders`).
- Use OpenAPI 3.0 (Swagger) for all public APIs.
- DTOs in dedicated packages; no entity exposure in API responses.
- Validation: Jakarta Validation (`@NotNull`, `@Size`, `@Valid`) on request bodies.

## Database

- JPA entities in `*.entity` package; repositories in `*.repository`.
- Use schema names for multi-schema setups (`auth_db`, `order_db`, etc.).
- Migrations: Flyway or Liquibase; versioned scripts under `src/main/resources/db/migration`.

## Resilience and Observability

- Use **Resilience4j** for circuit breaker, retry, timeout, bulkhead.
- Log with **structured fields** (e.g. MDC: `traceId`, `userId`); no secrets in logs.
- **OpenTelemetry** for tracing; propagate trace context in HTTP and Kafka.

## Security

- No secrets in code or in repo; use AWS Secrets Manager / Parameter Store.
- Validate and sanitize all inputs; use parameterized queries only.
- Use **bcrypt** for password hashing.

## Testing

- **Unit**: JUnit 5, Mockito; high coverage for services.
- **Integration**: Testcontainers for MySQL, Kafka, Redis where used.
- **Contract**: Consider Pact for consumer-driven contracts between gateway and services.

## Formatting

- Indentation: 4 spaces (Java).
- Line length: 120 characters max; break sensibly.
- EditorConfig / Spotless recommended for consistency.
