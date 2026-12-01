# Cosmo Cats Marketplace

Spring Boot REST API for a PostgreSQL-backed product catalog, categories, and orders.

## Requirements

- JDK 17 or later.
- Maven is provided by the Maven Wrapper.
- Docker with Linux containers (PostgreSQL and integration tests).

## Run

```shell
java scripts/DevJwt.java
docker compose --profile security up -d --wait
export MARKETPLACE_API_KEY="$(cat .local-security/api-key.txt)"
./mvnw spring-boot:run
```

In PowerShell:

```powershell
java scripts/DevJwt.java
docker compose --profile security up -d --wait
$env:MARKETPLACE_API_KEY = Get-Content .local-security/api-key.txt
.\mvnw.cmd spring-boot:run
```

Use JDK 17+ on `PATH` and in `JAVA_HOME`.
The generator creates local demonstration credentials and a JWT valid for 15 minutes;
rerun it to refresh the token. Only the public JWK is mounted into WireMock.
See [Lab 4 security and HTTP examples](docs/lab4.md) for authenticated requests,
external provider settings, and the explicit local `no-auth` profile.

The APIs are available at `/api/v1/products`, `/api/v1/categories`, and `/api/v1/orders`.
Database setup, schema, HTTP examples, and Lab 3 requirements are documented in [docs/lab3.md](docs/lab3.md).
The default local database credentials are `cosmocats` / `cosmocats`; override `DB_URL`, `DB_USER`, and `DB_PASSWORD` as needed.

Every API request requires both `Authorization: Bearer <JWT>` and `X-API-Key`
in the default profile. GET requires `marketplace:read`; POST, PUT, and DELETE
require `marketplace:write`. The OpenAPI product contract is in
`src/main/resources/api-specs/consumer-api-spec.yaml`.

## Tests and coverage

```shell
./mvnw clean verify
```

Tests follow the Maven layout in `src/test/java`, mirroring the application
packages in `src/main/java`:

- Service unit tests use JUnit Jupiter, Mockito, and AssertJ without starting Spring.
- Security tests cover missing/incorrect API keys, mock users/JWTs, real RS256
  signatures through an HTTP JWKS endpoint, issuer/audience/expiry validation,
  scope-based access, and direct service method authorization.
- MVC tests use `@WebMvcTest`, `MockMvc`, and `@MockitoBean` to verify HTTP responses,
  request validation, pagination boundaries, and error responses.
- Repository, mapper, cart, product, and order tests exercise their real implementations.
- PostgreSQL Testcontainers integration tests verify JPA CRUD, migrations, constraints,
  order snapshots, and persistence across cleared EntityManager contexts.
- Application tests exercise HTTP CRUD for products, categories, and orders.
- Database integration tests use a partial `@DataJpaTest` context.
- Docker must be running; database tests fail rather than silently skip when it is unavailable.

JaCoCo runs with the tests and generates HTML, XML, and CSV reports during
`verify`. The build requires at least 80% line coverage and 80% branch coverage
across the application, without package or class exclusions.

- Coverage report: `target/site/jacoco/index.html`.
- Test results: `target/surefire-reports`.
- Run a test class: `./mvnw -Dtest=ProductServiceTest test`.

Mockito is configured as a JVM agent alongside JaCoCo, avoiding dynamic agent
attachment during tests.

If Maven cannot remove an existing `target` directory on Windows, stop any
process using the build output, then run from the project root in PowerShell:

```powershell
Remove-Item -LiteralPath .\target -Recurse -Force
.\mvnw.cmd clean verify
```

## Continuous integration

The CI workflow runs `clean verify` on Temurin 17 and 25 for pull requests,
pushes to `main`, `lab2`, `lab3`, and `lab4`, and manual runs. Test and coverage reports are
uploaded separately for each Java version and retained for 14 days.
