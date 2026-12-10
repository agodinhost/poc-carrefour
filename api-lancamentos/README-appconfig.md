# Azure App Configuration on Azure — Spring Boot demo

A small Spring Boot application that reads the same configuration keys from two different
places, depending on the active profile:

| Profile | Configuration source | Credentials needed |
|---|---|---|
| `local` (default) | `application-local.yml` | none |
| `dev` | Azure App Configuration, label `dev` | yes |
| `hml` | Azure App Configuration, label `hml` | yes |
| `prd` | Azure App Configuration, label `prd` | yes |

The Java code never changes: `DemoProperties` binds `demo.greeting`, `demo.retry-count`
and `demo.feature.*` in every environment.

**Stack:** Java 21 · Gradle 8.14 (wrapper) · Spring Boot 3.5.16 · Spring Cloud Azure 6.6.0.

## How the same names work everywhere

In Azure App Configuration the keys are:

| Azure key | Spring property |
|---|---|
| `myapp/demo/greeting` | `demo.greeting` |
| `myapp/demo/retry-count` | `demo.retry-count` |
| `myapp/demo/feature/new-ui` | `demo.feature.new-ui` |
| `myapp/demo/feature/banner-text` | `demo.feature.banner-text` |

`spring.cloud.azure.appconfiguration.stores[0].trim-key-prefix: myapp` strips the `myapp`
prefix and the provider maps `/` to `.`, so the keys land on exactly the same properties
as the YAML file. One store is enough: **`dev`, `hml` and `prd` are labels**, and
`label-filter: ${spring.profiles.active}` selects the one matching the active profile
(this is also the provider's default).

`selects[0].key-filter` is `myapp`, **without** a trailing `*`: the provider appends its
own `*` before querying. `myapp/*` would be sent as `myapp/**`, which App Configuration
answers with `400 Bad Request`; that error is swallowed at startup, so you get a running
application with none of the values (and `demo.feature` bound to `null`).

The environment-specific files are therefore tiny:

```yaml
# application-dev.yml (identical in application-hml.yml and application-prd.yml)
spring:
  config:
    import: azureAppConfiguration
```

Only when the import executes does the provider read
`spring.cloud.azure.appconfiguration.*`. The `local` profile sets
`spring.cloud.azure.appconfiguration.enabled: false` so the inherited (empty) store
definition is not validated at startup, and it never imports anything.

Both credentials are referenced with placeholders **inside `application.yml`**:

```yaml
endpoint: ${AZURE_APPCONFIG_ENDPOINT:}
connection-string: ${AZURE_APPCONFIG_CONNECTION_STRING:}
```

Do not set them with indexed environment variables such as
`SPRING_CLOUD_AZURE_APPCONFIGURATION_STORES_0_CONNECTIONSTRING`. An environment variable
that contributes to the `stores` list becomes the only source for that list, so the
`selects`/`trim-key-prefix` settings written in `application.yml` are dropped. Without
them the provider falls back to its default key filter `/application/`, finds nothing,
and the application still starts with an empty configuration. Keep both placeholders in
the file and set only one of the two variables (the provider rejects endpoint and
connection string at the same time).

## Run locally (no Azure)

```bash
./gradlew bootRun
```

```bash
curl http://localhost:8080/api/config
```

```json
{
  "activeProfiles": ["local"],
  "greeting": "Hello from application-local.yml",
  "retryCount": 3,
  "newUi": false,
  "bannerText": "Local banner",
  "greetingValueSource": "class path resource [application-local.yml] ..."
}
```

`greetingValueSource` reports the origin of `demo.greeting`; locally it points at the YAML
document (in the cloud profiles it reports `"unknown"`, see below).

## Set up Azure App Configuration

One script creates everything: the resource group, the App Configuration store, read
access for your user, and all `myapp/demo/*` keys under the `dev`, `hml` and `prd` labels.

```bash
az login
./scripts/seed-appconfig.sh
```

Optional arguments: `./scripts/seed-appconfig.sh [store-name] [resource-group] [location]`
(defaults `appconfig-demo`, `rg-appconfig-demo`, `brazilsouth`). The script is idempotent,
so rerunning it just overwrites the values.

It prints the store endpoint and the command to start the app. The script's
`az appconfig kv` calls take only `--name` (those commands have no `--resource-group`
option; verified with Azure CLI 2.94.1), so an older CLI that still requires it will need
the script adjusted.

Granting `App Configuration Data Reader` only works for accounts Entra ID can resolve.
The script resolves the signed-in user with `az ad signed-in-user show`; for a personal
Microsoft account that call fails, the role assignment is skipped with a message, and
only the access-key (connection string) path below will work. In Azure, the same code
authenticates with the app's Managed Identity when one is assigned to the compute
resource.

## Run against Azure

```bash
./seed-appconfig.sh appconfig-demo-woody

export AZURE_APPCONFIG_ENDPOINT=https://appconfig-demo-woody.azconfig.io
# export AZURE_APPCONFIG_ENDPOINT=https://<store-name>.azconfig.io

./gradlew bootRun --args='--spring.profiles.active=dev'
# or: ./gradlew bootRun --args='--spring.profiles.active=hml'
```

On Windows, set the variable in the **same** terminal window you run Gradle from
(`setx` only affects terminals opened afterwards):

```bat
set AZURE_APPCONFIG_ENDPOINT=https://appconfig-demo-woody.azconfig.io
gradlew bootRun --args="--spring.profiles.active=dev"
```

```powershell
$env:AZURE_APPCONFIG_ENDPOINT = "https://appconfig-demo-woody.azconfig.io"
.\gradlew bootRun --args="--spring.profiles.active=dev"
```

If the variable is missing, the store has no endpoint, so the Azure resolver declines the
import and startup fails with `Unable to load config data from 'azureAppConfiguration'` /
`File extension is not known to any PropertySourceLoader`. That error always means the
endpoint (or connection string) is not visible to the Gradle process, not a broken profile.

Authentication uses `DefaultAzureCredential`: `az login` locally, Managed Identity in Azure.
The signed-in identity needs the `App Configuration Data Reader` role **on the store**
(the subscription-level `Reader`/`Contributor` is not enough for the data plane). Without
it every call fails with `403 Forbidden`.

### Connection string instead of Entra ID

Useful for a quick check with a store that allows key-based auth, and the only path that
works with a personal Microsoft account login:

```bash
unset AZURE_APPCONFIG_ENDPOINT
export AZURE_APPCONFIG_CONNECTION_STRING=$(az appconfig credential list \
  --name <store-name> --resource-group <resource-group> \
  --query "[?name=='Primary'].connectionString" -o tsv)
./gradlew bootRun --args='--spring.profiles.active=dev'
```

On Windows cmd use `set AZURE_APPCONFIG_ENDPOINT=` and
`for /f %i in ('az appconfig credential list --name <store-name> --resource-group <resource-group> --query "[?name=='Primary'].connectionString" -o tsv') do set AZURE_APPCONFIG_CONNECTION_STRING=%i`,
or use `$env:` assignments in PowerShell.

Leave `AZURE_APPCONFIG_ENDPOINT` unset when using a connection string: the provider
rejects endpoint + connection string at the same time. Never commit either value;
`.env.example` lists the supported variables and `.env` is gitignored.

Verified output with a seeded store:

```json
{
  "activeProfiles": ["dev"],
  "greeting": "Hello from Azure App Configuration (dev)",
  "retryCount": 2,
  "newUi": true,
  "bannerText": "Banner from dev",
  "greetingValueSource": "unknown"
}
```

`greetingValueSource` is populated for YAML values only. Values loaded from App
Configuration carry no `Origin`, so the field reports `"unknown"` in the cloud profiles.

### Important: Azure App Configuration Store Name Uniqueness

The Azure App Configuration store name is globally unique across all Azure subscriptions and tenants, not just within your subscription or resource group.

When creating a store named `appconfig-demo`, Azure attempts to reserve the public endpoint:

`https://appconfig-demo.azconfig.io`

Because this endpoint must be unique worldwide, store creation will fail if any Azure customer already owns a store with the same name, even if it belongs to a different subscription, tenant, or Microsoft account.

For demo, training, or personal environments, prefer unique names such as:

- `appconfig-demo-yourname`
- `appconfig-demo-company`
- `appconfig-demo-12345`

or generate a unique suffix automatically.

If the script reports that the store name is already in use and you cannot find the resource in your subscription, this is expected behavior. The conflicting store is owned by another Azure customer and is not visible to your account.

## Build and test

```bash
./gradlew build    # compile + test
./gradlew test     # local-profile integration test only
```

The test starts the application with the `local` profile and verifies that the YAML values
bind to `DemoProperties` and are served by `GET /api/config`. The Azure profiles are not
covered by tests because they need a real store and credentials.

## Project layout

```
src/main/java/com/example/appconfig
├── AppConfigDemoApplication.java
├── config/DemoProperties.java          # demo.* bound the same way in every profile
└── web/ConfigController.java           # GET /api/config
src/main/resources
├── application.yml                     # shared settings + Azure store definition
├── application-local.yml               # plain YAML values, provider disabled
├── application-dev.yml                 # imports Azure App Configuration (label dev)
├── application-hml.yml                 # imports Azure App Configuration (label hml)
└── application-prd.yml                 # imports Azure App Configuration (label prd)
scripts/seed-appconfig.sh               # creates the store and keys for dev/hml/prd
```

## Notes and limitations

* Requires JDK 21 on the machine (or `org.gradle.java.installations.paths` pointing to one);
  the build uses a Java 21 toolchain.
* The three cloud profiles assume a single active profile, since the profile name doubles
  as the label. For richer setups use an explicit label property per profile.
* Provider-level mistakes (wrong key filter, unreachable store) can leave the app running
  with no configuration instead of failing fast; check `GET /api/config` after switching
  profiles.
* `hml`/`prd` point at the same store by default; in a real deployment give each
  environment its own store (or at least its own endpoint variable) and restrict the
  `prd` identity to read-only access.
* Upgrading to Spring Boot 4.x requires Spring Cloud Azure 7.x (`7.5.0` is tested with
  Boot 4.0–4.1); the property names used here stay the same.
