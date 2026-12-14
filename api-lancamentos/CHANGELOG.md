# Changelog

## 2026-12-13 — Remove the duplicated domain classes

### Context

`Lancamento` and `SaldoConsolidado` in `domain` held the same fields as `LancamentoDocument`
and `SaldoConsolidadoDocument` in `repository`. The services converted one class into the
other on each call, and each change had to be made in two places.

### Changed

- **`domain/Lancamento` and `domain/SaldoConsolidado` are deleted.** The document classes are
  the only model now.
- **The validation moved into `LancamentoService`.** A new private `validar` method applies the
  same rules and the same error messages.
- **`SaldoConsolidadoDocument` has `acumularOperacao`.** The method moved from `SaldoConsolidado`.
  It adds the credits and debits, recalculates the final balance and updates the last update
  time. A null total counts as zero.
- **`SaldoConsolidadoService` does not convert the object any more.** It reads the document,
  calls `acumularOperacao` on it, and saves it.

### Verification

- `./gradlew test --tests 'com.gec.carrefour.service.*' --tests 'com.gec.carrefour.repository.*' --tests 'com.gec.carrefour.controller.*'`
  passed. The app was not started, and no live Cosmos DB was used.

## 2026-12-13 — Use the Cosmos SDK directly with SQL queries in the repositories

### Context

The two repositories used the Spring Data Cosmos interface (JPA style). The interface
chose the write operation. It did not let the code say "insert, and fail if the
`Idempotency-Key` is already stored" in one place and "insert or replace" in another.

### Cause

The `save` method of the Spring Data interface is an upsert. The `LancamentoService`
needs a real insert. Its `save` must raise a `CosmosException` 409 when two requests
carry the same `Idempotency-Key`. An upsert hides the duplicate, so the user would get a
silent overwrite instead of the conflict the API promises. The
`SaldoConsolidadoRepository` does need an upsert. The interface could not give a clear
choice for each case.

### Changed

- **The documents are plain classes.** `LancamentoDocument` and `SaldoConsolidadoDocument`
  no longer have `@Container`, `@PartitionKey` or `@Id`. The JSON field names and the date
  formats are the same, so the stored data does not change.
- **The repositories are concrete classes.** Each is a `@Repository` class with the same
  bean name and the same method signatures. The services did not change.
- **The reads use Cosmos SQL.** Each query is a `SqlQuerySpec` with `SqlParameter`, and it
  sets the partition key with `CosmosQueryRequestOptions`.
- **The writes use the call that each case needs.** `LancamentoRepository.save` uses
  `createItem`, so a duplicate `Idempotency-Key` still raises a `CosmosException` 409.
  `SaldoConsolidadoRepository.save` uses `upsertItem`.
- **The extrato page uses `OFFSET` and `LIMIT`.** A second `SELECT VALUE COUNT(1)` query
  gives the total, and the result is a `PageImpl`.
- **The date bounds are text.** They use the pattern `yyyy-MM-dd'T'HH:mm:ss.SSS'Z'` in UTC,
  because Cosmos compares `dataHoraLancamento` as text.
- **The containers are lazy.** They are injected with `@Lazy @Qualifier("lancamentos")` and
  `@Lazy @Qualifier("saldosDiarios")`, so Spring Boot still opens no Cosmos DB
  connection at startup.
- **The tests changed with the design.** The four repository and document tests now check
  the method signatures, the SQL constants and the serialization, not the Spring Data
  annotations.

### Changed files

| File | Change |
| --- | --- |
| `src/main/java/com/gec/carrefour/repository/LancamentoDocument.java` | plain class, no Spring Data annotations |
| `src/main/java/com/gec/carrefour/repository/SaldoConsolidadoDocument.java` | plain class, no Spring Data annotations |
| `src/main/java/com/gec/carrefour/repository/LancamentoRepository.java` | `@Repository` class with `createItem` and SQL reads |
| `src/main/java/com/gec/carrefour/repository/SaldoConsolidadoRepository.java` | `@Repository` class with `upsertItem` and a SQL read |
| `src/test/java/com/gec/carrefour/repository/*.java` | four tests updated to the new design |

### Notes

- The Spring Data Cosmos dependency and `AbstractCosmosConfiguration` are still in the
  project. Nothing uses them now, but they were not removed.
- `CosmosDbBootstrap` still creates the `local` containers with `IndexingMode.NONE`. A
  query that filters or sorts on `dataHoraLancamento` may not use an index.

### Verification

- `./gradlew test --tests 'com.gec.carrefour.repository.*' --tests 'com.gec.carrefour.service.*'`
  passed with 0 failures.
- A real insert, a 409 on a duplicate `Idempotency-Key`, an upsert and a startup with no
  Cosmos DB connection were not tested against a live database.

## 2026-12-13 — Validate request dates (dd/MM/yyyy) and fix Jackson record deserialization

### Context

Two problems appeared when hitting the lancamento endpoints:

1. A date sent in the Brazilian format (`dd/MM/yyyy`) failed. The controllers expected
   `yyyy-MM-dd`, so the request failed with HTTP 500 (internal server error).
2. Jackson could not deserialize the request and response records. The shared ObjectMapper
   refused the record constructors ("no default json constructor").

### Cause

The date parameters were bound with `@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)`,
so any `dd/MM/yyyy` value failed the conversion before the controller ran. The ObjectMapper
created by `XJson` set `ConstructorDetector.EXPLICIT_ONLY`, which blocks Jackson's implicit
creator detection, so records (which have no default constructor) could not be built from
JSON.

### Fixed

- **Invalid dates now raise `RegraNegocioException`.** A value that is not a real date
  (for example `31/02/2026`) or not in a supported format raises `RegraNegocioException`.
  The global handler maps it to HTTP 422 Unprocessable Entity, not HTTP 500.
- **`dd/MM/yyyy` is the primary date format.** The LancamentoController date parameters
  (`dataInicio`, `dataFim`) and the SaldoConsolidadoController `data` parameter are parsed
  with the new `DateParamParser`.
- **Record deserialization works again.** `XJson` no longer forces
  `ConstructorDetector.EXPLICIT_ONLY`, so the record DTOs can be deserialized from JSON.

### Changed files

| File | Change |
| --- | --- |
| `src/main/java/com/gec/commons/XJson.java` | removed the `ConstructorDetector.EXPLICIT_ONLY` setup and its import |
| `src/main/java/com/gec/carrefour/controller/DateParamParser.java` | new: parses request date params as `dd/MM/yyyy` and throws `RegraNegocioException` on invalid dates |
| `src/main/java/com/gec/carrefour/controller/LancamentoController.java` | `dataInicio` and `dataFim` are parsed with `DateParamParser` |
| `src/main/java/com/gec/carrefour/controller/SaldoConsolidadoController.java` | the `data` param is parsed with `DateParamParser` |

### Notes

- `yyyy-MM-dd` is still accepted as a fallback, so existing callers keep working.
- A date that matches `dd/MM/yyyy` but is not a real date (for example `31/02/2026`) is
  rejected.

### Verification

- `./gradlew test` passed with 0 failures.
- `31/02/2026` returns HTTP 422 with the RegraNegocio message.
- `01/12/2026` reaches the service as `LocalDate.of(2026, 12, 1)`.
- POST /v1/lancamentos with a JSON body deserializes into `LancamentoRequest` using the
  app ObjectMapper and returns 201.

## 2026-12-13 — Add Swagger (OpenAPI 3) documentation

### Context

The two controllers, `LancamentoController` and `SaldoConsolidadoController`, had no
interactive API documentation. Clients had to read the source to learn the paths, headers
and payloads.

### Added

- **springdoc dependency.** `org.springdoc:springdoc-openapi-starter-webmvc-ui:2.10.0`
  generates the OpenAPI 3 contract and serves the Swagger UI. The 2.10.x line is built for
  Spring Boot 3.5.x.

- **OpenAPI metadata.** `OpenApiConfig` defines the API title, version and description.
  The version defaults to `0.0.1-SNAPSHOT`.

- **Controller annotations.** Each controller has a `@Tag`, and each endpoint has an
  `@Operation` with a summary and a description. Validation rules, request headers and
  response types are picked up from the existing code.

### Endpoints

| URL | Content |
| --- | --- |
| [/swagger-ui.html](http://localhost:8080/swagger-ui/index.html) | Swagger UI |
| [/v3/api-docs](http://localhost:8080/v3/api-docs) | OpenAPI 3 JSON contract |

### Changed files

| File | Change |
| --- | --- |
| `build.gradle` | adds the springdoc OpenAPI starter |
| `src/main/java/com/gec/carrefour/config/OpenApiConfig.java` | new: `OpenAPI` bean with title, version and description |
| `src/main/java/com/gec/carrefour/controller/LancamentoController.java` | adds `@Tag` and `@Operation` |
| `src/main/java/com/gec/carrefour/controller/SaldoConsolidadoController.java` | adds `@Tag` and `@Operation` |

### Notes

- No endpoint behaviour changed. The annotations are documentation only.
- Swagger UI is enabled in every profile. To turn it off in production, set
  `springdoc.api-docs.enabled=false` and `springdoc.swagger-ui.enabled=false`.

### Verification

- `./gradlew compileJava` passed with the new dependency and annotations.
- The application was not started, so the Swagger UI and `/v3/api-docs` were not opened.

## 2026-12-13 — Fix startup in the default profile (`local`)

### Context

The default profile is `local`. After the controllers, services, repositories and
repositories' documents were added, the application failed during startup with:

```
Parameter 0 of constructor in com.gec.carrefour.service.LancamentoService required a bean
of type 'com.gec.carrefour.repository.LancamentoRepository' that could not be found.
```

### Cause

Spring Data Cosmos creates the repository beans only when it finds a `CosmosTemplate`
bean. The application builds its own Cosmos DB client beans in `CosmosDbBeans` and reads
its own `cosmosdb.*` settings, so the Spring Data Cosmos auto-configuration never
produced a template, and neither repository was created. The services that inject the
repositories could not be built, and the context refresh was cancelled.

### Fixed

- **The repositories had no `CosmosTemplate`.** `CosmosDbBeans` now extends
  `AbstractCosmosConfiguration`, which adds the `CosmosTemplate` and mapping beans that
  Spring Data Cosmos uses. Two methods supply the project's own settings:
  - `getDatabaseName()` returns `cosmosdb.database`.
  - `getMappingBasePackages()` returns `com.gec.carrefour.repository`, where the two
    document classes live.

- **Spring Data Cosmos had no client builder.** Spring Data Cosmos builds its own async
  client from a `CosmosClientBuilder`. A new lazy `cosmosClientBuilder` bean uses the same
  `cosmosdb.endpoint`, `cosmosdb.key`, gateway mode, Eventual consistency and write
  settings as the existing client bean. Building a client does not open a connection, so
  startup still reaches no Cosmos DB resource, and the existing `@Lazy` client beans keep
their behaviour.

### Changed files

| File | Change |
| --- | --- |
| `src/main/java/com/gec/carrefour/config/CosmosDbBeans.java` | extends `AbstractCosmosConfiguration`; adds `getDatabaseName()`, `getMappingBasePackages()` and the lazy `cosmosClientBuilder` bean |

### Notes

- The `cosmosdb.*` settings stay the only source of Cosmos DB configuration. No
  `spring.cloud.azure.cosmos.*` property was added.
- No controller, service, repository or document was changed.

### Verification

- `./gradlew bootRun` in the default profile: `Started MainApplication in 7.651 seconds`,
  Tomcat on port 8080, and the services and controllers with the repositories created.
- `GET /api/config` returned the `application-local.yml` values with
  `activeProfiles: ["local"]`; `GET /actuator/health` returned 200.
- No request was made to Cosmos DB. A real save and read against the database was not
  tested.

## 2026-12-10 — Fix startup with the online profiles (`dev`, `hml`, `prd`)

### Context

The `local` profile worked, but every online profile failed or silently ran without
telemetry. Two independent problems were involved, both in how configuration reaches
the application.

### Fixed

- **Startup crash `Missing 'InstrumentationKey'` with an online profile.**
  `.env` stored the Application Insights connection string in shell style
  (`APPLICATIONINSIGHTS_CONNECTION_STRING_DEV='InstrumentationKey=...'`). When the value
  is read as a Spring property, the surrounding quotes are part of the value, so the
  string began with `'InstrumentationKey` and the Azure Monitor exporter rejected it,
  aborting startup. The quotes were removed from `.env`.

- **Online profiles could not see `AZURE_APPCONFIG_ENDPOINT` unless it was exported by
  hand.** `./gradlew bootRun --args='--spring.profiles.active=dev'` in a fresh terminal
  (or a plain IDE run configuration) therefore failed with the misleading
  `Unable to load config data from 'azureAppConfiguration'` /
  `File extension is not known to any PropertySourceLoader`, even with `az login` done —
  `az login` provides credentials, not the store endpoint. `application.yml` now loads the
  project's `.env` with
  `spring.config.import: optional:file:.env[.properties]`.
  The import is optional (missing file is skipped), lower precedence than the profile
  documents, and does not replace real environment variables.

- **`TracingIntegrationTest.inboundTraceparentIsContinuedAsParentContext` failed.**
  The test declared no profile, so it inherited the default `local`, which disables the
  OpenTelemetry SDK: the server reported a zeroed span context and could not continue the
  inbound `traceparent`. The test now sets `otel.sdk.disabled=false` so the real tracer and
  W3C propagator are used; with no connection string the starter keeps the instrumentation
  and disables only the exporter, which is what the test asserts.

- **The Application Insights connection string was ignored, so no telemetry was exported.**
  `.env`/`.env.example` defined an empty `APPLICATIONINSIGHTS_CONNECTION_STRING`. Spring
  maps that environment variable onto the very property the starter reads
  (`applicationinsights.connection.string`), and the environment has higher precedence
  than `application-dev.yml`, so the empty generic value shadowed
  `${APPLICATIONINSIGHTS_CONNECTION_STRING_DEV}`. The generic entry is now commented out
  and documented as "only set it when you need the fallback".

### Changed files

| File | Change |
| --- | --- |
| `src/main/resources/application.yml` | `spring.config.import: optional:file:.env[.properties]` plus comments |
| `src/test/java/com/gec/demos/otel/TracingIntegrationTest.java` | enables the OTel SDK for the test context (`otel.sdk.disabled=false`) |
| `.env` | removed quoting around values; commented out the empty generic connection string (local, gitignored) |
| `.env.example` | documented plain values (no quotes), `.env` being loaded automatically, and why the generic connection string must stay commented out when unused |

### Notes

- `local` behaves exactly as before: `.env` is loaded but the profile still imports no
  Azure configuration (`spring.cloud.azure.appconfiguration.enabled: false`) and keeps
  OpenTelemetry disabled.
- Values in `.env` are now read by Spring as properties. Plain `KEY=value` lines work for
  both a shell `source .env` and Spring; quotes only worked for the shell.
- `.env` is gitignored and was not committed.

### Verification

- `dev`, `hml` and `prd`: started with `SPRING_PROFILES_ACTIVE=<profile> ./gradlew bootRun`
  in a shell with **no** exported Azure variables; `GET /api/config` returned the label's
  values from Azure App Configuration; `dev` logged no
  "Unable to find the Application Insights connection string" warning.
- `local`: `GET /api/config` still returns the `application-local.yml` values and the
  origin of `DemoConfig`.
- `./gradlew test`: all 5 tests pass.
