# OpenTelemetry on Azure — Spring Boot demo

A small Java 21 / Spring Boot service that shows the Microsoft-recommended OpenTelemetry setup for
Java on Azure: the **Azure Monitor OpenTelemetry Distro**, exporting to **Application Insights**
backed by a **Log Analytics workspace**, with **JSON logs**, **native OpenTelemetry trace ids**, and
an application-level **`correlationId`** for functional tracing.

One HTTP call exercises the whole chain:

```bash
curl -H 'X-Correlation-Id: checkout-2026-0001' http://localhost:8080/api/orders/A-1001
```

```json
{
  "orderId": "A-1001",
  "status": "CONFIRMED",
  "inventory": {
    "available": 42,
    "warehouse": "WH-01",
    "traceId": "fa9fa3444146d379de25ea4033be9efe"
  },
  "correlationId": "checkout-2026-0001",
  "traceId": "fa9fa3444146d379de25ea4033be9efe",
  "spanId": "ca0ccc4614455951"
}
```

The matching log line (one JSON object per line):

```json
{
  "@timestamp": "2026-12-09T00:07:38.7729991-03:00",
  "@version": "1",
  "message": "Processing order A-1001",
  "logger_name": "order.com.gec.demo.otel.OrderService",
  "thread_name": "http-nio-8080-exec-1",
  "level": "INFO",
  "level_value": 20000,
  "correlationId": "checkout-2026-0001",
  "trace_id": "fa9fa3444146d379de25ea4033be9efe",
  "trace_flags": "01",
  "span_id": "ca0ccc4614455951",
  "service": "otel-demo"
}
```

Same `traceId` in the response, in every log line of the request, and in Application Insights —
that is the point of the demo.

## Stack

| Concern | Choice | Version |
| --- | --- | --- |
| Language | Java (toolchain) | 21 |
| Build | Gradle wrapper, Groovy DSL | 8.14.3 |
| Framework | Spring Boot (`spring-boot-starter-web`) | 3.5.16 |
| OpenTelemetry on Azure | `com.azure.spring:spring-cloud-azure-starter-monitor` (Azure Monitor OpenTelemetry Distro) | 6.6.0 |
| Telemetry backend | Azure Monitor / Application Insights, workspace-based | — |
| Log store / KQL | Log Analytics workspace | — |
| JSON logs | `net.logstash.logback:logstash-logback-encoder` | 8.1 |
| Trace context | W3C `traceparent` (OTel SDK) | 1.58.0 |
| Tests | JUnit 5 + Spring Boot Test + AssertJ | managed by Boot |

### Why these pieces

- **`spring-cloud-azure-starter-monitor`** is the Spring Boot flavour of the Azure Monitor
  OpenTelemetry Distro. It auto-configures the OpenTelemetry SDK and the Azure Monitor exporters,
  instruments Spring MVC, `RestTemplate`, and Logback, and still lets the application use the plain
  OTel API for custom spans. Nothing needs a `-javaagent` flag.
- **`logstash-logback-encoder` 8.1** is the Jackson 2 line; 9.x requires Jackson 3, which Spring
  Boot 3.5 does not use.
- **OTel BOM 1.58.0 is imported explicitly.** Spring Boot 3.5.16 manages OpenTelemetry at 1.49.0,
  but the OTel Spring Boot starter 2.24 pulled in by `spring-cloud-azure-starter-monitor` 6.6.0
  needs the 1.58 SDK line. Without the BOM override, startup fails with
  `NoClassDefFoundError: io/opentelemetry/common/ComponentLoader` and then with
  `UnsupportedOperationException` in the SDK autoconfigure builder. 1.58.0 is the version the
  Azure starter itself declares.

## Architecture

```
                 ┌──────────────────────────── otel-demo (port 8080) ─────────────────────────────┐
 client ───────► │ CorrelationIdFilter ──► OrderController ──► OrderService (explicit span)       │
 X-Correlation-Id│        │ MDC                    │                    │                         │
                 │        │                        │                    ▼                         │
                 │        │                        │             InventoryClient ──► RestTemplate │
                 │        │                        │                    │  (client span,          │
                 │        │                        │                    │   traceparent header)   │
                 │        │                        │                    ▼                         │
                 │        │                        │             InventoryController              │
                 │        │                        │             (second server span)             │
                 └────────┼────────────────────────┴──────────────────────────────────────────────┘
                          │ JSON logs (stdout)  OTLP/HTTP
                          ▼                        ▼
                    container / App Service /   Azure Monitor OpenTelemetry Distro ──► Application
                    Log Analytics                              ──► Log Analytics workspace
```

- The demo calls **itself** over HTTP to simulate a second service without needing a second
  deployment. The `InventoryController` request is a real remote call: it gets its own server span,
  a new `spanId`, and the same `traceId` propagated through the `traceparent` header.
- `OrderService` opens an explicit business span, `order.process`, and sets
  `app.order_id` and `app.correlation_id` on it. These become custom dimensions in Application
  Insights.

### Two different ids, on purpose

| Id | What it is | Where it comes from | Where to find it |
| --- | --- | --- | --- |
| `traceId` / `spanId` | Technical W3C OpenTelemetry context | OTel SDK, propagated automatically | Response body, JSON logs (`trace_id`, `span_id`), App Insights `operation_Id` |
| `correlationId` | Functional/business correlation | `X-Correlation-Id` header (generated if missing) | Response header + body, JSON logs, App Insights `customDimensions.correlationId` |

The trace id tells you how the request flowed through the system. The correlation id tells you
*which business operation* it belonged to — it survives across services, retries, and asynchronous
work, even where a new trace begins.

## Environments and profiles

The demo runs under four Spring profiles. They all run the same code; a profile decides whether
OpenTelemetry is on, which Application Insights resource receives telemetry, how verbose the logs
are, and (through the Azure resources) how long the data is kept.

| Profile | OpenTelemetry | Telemetry destination | Retention | App log level |
| --- | --- | --- | --- | --- |
| `local` | **off** | nowhere — JSON logs on stdout only | whatever the local log sink keeps | `DEBUG` |
| `dev` | on | `appi-otel-demo-dev` (own resource group + workspace) | **7 days** | `DEBUG` |
| `hml` | on | `appi-otel-demo-hml` | **30 days** | `INFO` |
| `prd` | on | `appi-otel-demo-prd` | **90 days** | `INFO` |

```bash
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun   # logs only, no spans, no export
SPRING_PROFILES_ACTIVE=dev   ./gradlew bootRun   # OTel -> Application Insights (dev)
```

On Git Bash the `VAR=value command` form above works as is; elsewhere use
`./gradlew bootRun --args='--spring.profiles.active=dev'`.

Isolation is by **resource**, not by configuration trickery: each environment gets its own
resource group, Log Analytics workspace, and Application Insights resource, so retention, cost,
access control, and queries never mix. The profile only selects the connection string and tags
telemetry with `deployment.environment.name` (`dev`/`hml`/`prd`), which lands in
`customDimensions`/`Properties` and is useful when the same query is run against more than one
environment.

With **no profile active** you get the original pre-profile behaviour: the OTel SDK is built, trace
ids and JSON logs work, nothing is exported. The integration test runs in that mode.

### What `local` turns off

`local` sets `otel.sdk.disabled=true` and disables the OTel Logback appender, so no SDK, no spans,
and no exporter are created. Log lines keep `service`, `env`, `logger_name`, `thread_name`, `level`,
`message` and `correlationId`, but **not** `trace_id`/`span_id`, and `/api/orders/{id}` returns
zeroed `traceId`/`spanId`. That is the point: a profile that proves the logs stand on their own
without telemetry.

## Data retention

Retention is **not** an application setting. The app can only choose which Application Insights
resource it sends to; how long the data is kept is a property of the Azure Monitor resources. That
is why each environment has its own workspace, and why `scripts/create-azure-resources.sh` applies
the window per environment.

| Data | Stored in | Retention controlled by |
| --- | --- | --- |
| JSON logs | `AppTraces` | table retention (`--retention-time`) |
| Server spans (requests) | `AppRequests` | table retention |
| Client/internal spans (`order.process`, RestTemplate) | `AppDependencies` | table retention |
| Exceptions | `AppExceptions` | table retention |
| OTel metrics | `AppMetrics` | table retention |
| Pre-aggregated standard metrics | Application Insights metrics store | fixed 90 days at 1-minute granularity; not configurable per environment |

How the three windows are met:

- `dev` → **7 days**. The workspace default is 30 days, but Azure accepts 4 days and up as
  interactive retention, so a 7-day window is set on the workspace and on the `App*` tables.
- `hml` → **30 days**, the workspace/table default, so no extra retention charge.
- `prd` → **90 days**. Interactive retention beyond 31 days is billed on top of ingestion.
- `totalRetentionInDays` is set to `-1` (same as interactive retention) for every table, so nothing
  is archived to long-term storage and no archive cost is added.
- The `App*` tables shipped by Application Insights keep data for **90 days by default and do not
  inherit the workspace default**, so they must be lowered individually. The script does that for
  every `App*` table it finds.
- Those tables only exist after the first telemetry arrives. On a brand-new environment the script
  warns and skips them; run it again after the app has sent a request.

Verify what is actually applied:

```bash
az monitor log-analytics workspace show -g rg-otel-demo-dev -n log-otel-demo-dev \
  --query retentionInDays --output tsv

az monitor log-analytics workspace table list -g rg-otel-demo-dev -n log-otel-demo-dev \
  --query "[?starts_with(name, 'App')].[name, retentionInDays]" --output table
```

For `local` there is nothing to retain in Azure, so a one-week window there means “your local log
sink keeps a week”, which is a container/platform log setting (App Service log retention,
`json-file` `max-file`/`max-size`, or your log shipper), not something this application controls.

## Run locally (no Azure)

Only a JDK 21 is required; the Gradle wrapper downloads Gradle.

Logs only, no OpenTelemetry:

```bash
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

OpenTelemetry on with trace ids but no export (the pre-profile behaviour, no profile active):

```bash
./gradlew bootRun
```

Then:

```bash
curl -H 'X-Correlation-Id: checkout-2026-0001' http://localhost:8080/api/orders/A-1001
```

Without `APPLICATIONINSIGHTS_CONNECTION_STRING` the distro still builds the OpenTelemetry SDK, so
trace ids and JSON logs behave exactly as in Azure; only export is skipped. You will see:

```
Unable to find the Application Insights connection string. The telemetry data won't be sent to Azure.
```

To inspect the business span without Azure, add the OTel logging exporter by starting with:

```bash
OTEL_TRACES_EXPORTER=logging ./gradlew bootRun
```

## Run against Azure

1. Create the resources for one environment (requires Azure CLI and `az login`):

   ```bash
   ./scripts/create-azure-resources.sh dev
   ./scripts/create-azure-resources.sh hml
   ./scripts/create-azure-resources.sh prd
   ```

   The environment defaults to `dev`; retention defaults to 7/30/90 days and can be overridden
   with `RETENTION_DAYS`. The script is idempotent and creates a resource group, a Log Analytics
   workspace, and a workspace-based Application Insights resource, applies the retention, then
   prints the connection string, the profile to run, and the KQL queries. Override names with
   `AZURE_RESOURCE_GROUP`, `AZURE_LOCATION`, `LOG_ANALYTICS_WORKSPACE`, and `APP_INSIGHTS_NAME`
   (they default to `*-<env>`).

2. Start the app with that environment's connection string:

   ```bash
   export APPLICATIONINSIGHTS_CONNECTION_STRING_DEV='InstrumentationKey=...;IngestionEndpoint=...'
   SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
   ```

   Each profile reads its own variable first — `APPLICATIONINSIGHTS_CONNECTION_STRING_DEV`,
   `..._HML`, `..._PRD` — and falls back to the generic
   `APPLICATIONINSIGHTS_CONNECTION_STRING`. Or copy `.env.example` to `.env`. The property is
   `applicationinsights.connection.string` in `application.yml`.

3. Send traffic:

   ```bash
   curl -H 'X-Correlation-Id: checkout-2026-0001' http://localhost:8080/api/orders/A-1001
   ```

## Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/orders/{orderId}` | Business entry point: span `order.process`, calls inventory |
| `GET` | `/api/inventory/{itemId}` | Simulated downstream service |

Both return `traceId`/`spanId` of the server span handling the request.

## What you see in Application Insights

| OTel concept | Application Insights |
| --- | --- |
| Trace (`traceId`) | `operation_Id` |
| Server span for `/api/orders/...` | `AppRequests` row |
| Client span for the RestTemplate call | `AppDependencies` row (same `operation_Id`) |
| `order.process` span | `AppDependencies` row named `order.process` (internal span, exported as dependency) |
| Span attributes `app.order_id`, `app.correlation_id` | `Properties["app.order_id"]`, `Properties["app.correlation_id"]` |
| `correlationId` from MDC | `Properties.correlationId` on `AppTraces` |
| JSON log line | `AppTraces` (`Message` + `Properties`) |

In a workspace-based Application Insights resource, the Log Analytics tables under `AppRequests`,
`AppDependencies`, and `AppTraces` expose custom dimensions as the dynamic `Properties` column.

Queries (also printed by the setup script):

```kusto
// Full trace across requests and dependencies
union AppRequests, AppDependencies
| where OperationId == "<32-hex trace id>"
| project TimeGenerated, ItemType, Name, Target, DurationMs, Success, Id, OperationId
| order by TimeGenerated asc

// Everything logged for one functional operation
AppTraces
| where tostring(Properties.correlationId) == "checkout-2026-0001"
| project TimeGenerated, Message, OperationId, Properties

// Business span attributes
AppDependencies
| where Name == "order.process"
| project TimeGenerated, OperationId, Properties["app.order_id"], Properties["app.correlation_id"]
```

If you only see `AppRequests` and no `AppDependencies`, check that the `RestTemplate` used for the
downstream call is the Spring bean (`HttpClientConfig`), not `new RestTemplate()` created inline.

## Project layout

```
.
├── build.gradle                       # Boot 3.5.16, monitor starter 6.6.0, OTel BOM 1.58.0
├── settings.gradle
├── scripts/create-azure-resources.sh  # RG + Log Analytics + App Insights + retention (idempotent)
├── .env.example                       # per-environment connection strings
├── src/main/java/com/example/oteldemo
│   ├── OtelDemoApplication.java
│   ├── config/HttpClientConfig.java        # RestTemplate bean + correlation id interceptor
│   ├── web/CorrelationIdFilter.java        # X-Correlation-Id -> MDC, response header
│   ├── order/OrderController.java
│   ├── order/OrderService.java             # explicit OTel span "order.process"
│   ├── order/OrderResponse.java
│   ├── inventory/InventoryClient.java      # outgoing HTTP call
│   ├── inventory/InventoryController.java  # simulated second service
│   └── inventory/InventoryResponse.java
├── src/main/resources
│   ├── application.yml                     # base config + local/dev/hml/prd profile documents
│   └── logback-spring.xml                  # JSON encoder, MDC (trace_id/span_id/correlationId), env field
└── src/test/java/com/example/oteldemo
    └── TracingIntegrationTest.java
```

## Configuration

| Property / env var | Default | Meaning |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | none | `local`, `dev`, `hml`, or `prd`; none keeps OTel on but exports nowhere |
| `APPLICATIONINSIGHTS_CONNECTION_STRING_DEV` / `..._HML` / `..._PRD` | empty | Export target of each environment |
| `APPLICATIONINSIGHTS_CONNECTION_STRING` | empty | Fallback export target for `dev`/`hml`/`prd`; empty means SDK only, no export |
| `otel.resource.attributes.deployment.environment.name` | per profile | `dev`/`hml`/`prd`, exported as a custom dimension |
| `server.port` | `8080` | HTTP port |
| `demo.inventory.base-url` | `http://localhost:<running port>` | Override the downstream URL |
| `OTEL_TRACES_EXPORTER` | distro default | Set to `logging` to print spans locally |
| `OTEL_SDK_DISABLED` | `false` | Set to `true` to turn the SDK off entirely |
| `otel.instrumentation.logback-appender.experimental.capture-mdc-attributes` | `*` | MDC entries exported as log attributes to `AppTraces`; required for `correlationId`/`trace_id`/`span_id` on Azure log records |

## Tests

```bash
./gradlew test
```

`TracingIntegrationTest` asserts that:

- the response exposes a 32-hex `traceId` and 16-hex `spanId`;
- the downstream inventory call reports the **same** trace id;
- a caller-supplied `X-Correlation-Id` is echoed in the response header and body;
- a generated correlation id is returned when the caller sends none;
- an incoming W3C `traceparent` is adopted as the parent context.

## Notes and limitations

- Application Insights ingestion was verified against a real workspace-based resource: requests,
  dependencies, and traces arrived with matching `OperationId`s, the `order.process` span carried
  its custom attributes, and `AppTraces` records carried `correlationId`/`trace_id`/`span_id`. That
  required `otel.instrumentation.logback-appender.experimental.capture-mdc-attributes=*`; without
  it the distro exports only `LoggerName`, `LoggingLevel`, and `SourceType`.
- The distro exports legacy Application Insights telemetry, so spans appear in `AppRequests`,
  `AppDependencies`, and `AppTraces`, not in the newer `AppSpans`/`AppMetrics` OTel tables.
- The self-HTTP call is a demo device. In a real system each service would be its own deployment,
  and the `traceparent` header plus `X-Correlation-Id` are what carry context across the boundary.
- Profiles change what the app does; they cannot change retention. A profile can only point at a
  different Application Insights resource, and that resource's workspace owns the retention window.
- The 90-day window on `prd`, and any interactive retention past 31 days, has a cost separate from
  ingestion. The 7-day `dev` window is possible because Azure accepts interactive retention as low
  as 4 days, but the `App*` tables must be set explicitly — they default to 90 days regardless of
  the workspace default.
- Pre-aggregated Application Insights standard metrics are kept at 1-minute granularity for 90 days
  and are not affected by the workspace/table retention setting above.
- `local` produces no `trace_id`/`span_id` in the logs, so it cannot be used to debug distributed
  tracing; use `dev` for that.
