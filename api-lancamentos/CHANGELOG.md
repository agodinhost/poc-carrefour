# Changelog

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
  origin of `demo.greeting`.
- `./gradlew test`: all 5 tests pass.
