# Changelog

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
| `src/test/java/com/gec/otel/TracingIntegrationTest.java` | enables the OTel SDK for the test context (`otel.sdk.disabled=false`) |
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
