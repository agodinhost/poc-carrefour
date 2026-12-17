# worker - Azure Function

Azure Function that listens to the Service Bus topic `topic-api-lancamentos` and applies each
change-feed event to the daily consolidated balance in the Cosmos DB container `SaldosDiarios`.

- Topic trigger: `lancamento-events` (`ServiceBusTopicTrigger`).
- Subscription: `subscription-worker-api-lancamentos`.
- The message body is the Lancamento document as JSON. The function reads it with the
  `commons` library (`XObjMapper`, `com.gec.commons.domain.Lancamento`).

## What the function does

For each event it reads the balance of the merchant and of the civil day of the lançamento
(UTC). The document key is `{comercianteId}_{dataConsolidacao}`, the partition key is
`/comercianteId`.

| tipoLancamento | Change                        |
|----------------|-------------------------------|
| `CREDITO`      | `totalCreditos += valor`      |
| `DEBITO`       | `totalDebitos += valor`       |

After the update: `saldoFinal = totalCreditos - totalDebitos`, and `ultimaAtualizacao` is set to
the current instant.

The document is written back with a replace that checks the ETag. If two workers update the same
merchant and day at the same time, the loser reads the new document again and adds its value to it,
so no update is lost. Up to 5 rounds are tried.

A failure is rethrown on purpose: the Service Bus delivers the message again, so a transient error
does not lose the event. After the maximum delivery count the message goes to the dead-letter queue.

## Settings (Function App configuration)

| Name                            | Meaning                                              |
|---------------------------------|------------------------------------------------------|
| `SERVICEBUS_CONNECTION`         | Connection string with listen rights.                |
| `SERVICEBUS_TOPIC`              | Topic name. Default `topic-api-lancamentos`.         |
| `SERVICEBUS_WORKER_SUBSCRIPTION`| Subscription name. Default `subscription-worker-api-lancamentos`. |
| `COSMOSDB_ENDPOINT`             | Cosmos DB account endpoint.                          |
| `COSMOSDB_KEY`                  | Cosmos DB account key.                               |
| `COSMOSDB_CONNECTION`           | Optional. Full connection string; replaces endpoint + key. |
| `COSMOSDB_DATABASE`             | Database name. Default `API-Lancamentos`.            |
| `COSMOSDB_SALDOS_CONTAINER`     | Container name. Default `SaldosDiarios`.             |

The subscription must exist on the topic. The container `SaldosDiarios` must exist, with partition
key `/comercianteId`.

## Create the Azure resources

`scripts/create-worker-azure-resources.sh` creates the resource group, the Cosmos DB database and
container, the Service Bus topic and subscription, the storage account, the Function App and the
application settings. The script is idempotent, and it reads the keys from Azure:

```bash
./worker/scripts/create-worker-azure-resources.sh
```

## Build and run

```bash
./gradlew :worker:azureFunctionsPackage   # package into worker/build/azure-functions/
```

Then start the function in the package folder, so it finds the classes and the libraries:

```bash
cd worker/build/azure-functions/poc-carrefour-worker && func start
```

The local run needs `local.settings.json` in that folder. The package task copies it from
`worker/`. The host also needs a storage account: `UseDevelopmentStorage=true` means Azurite:

```bash
npx azurite --silent --location worker/build/azurite
```

Copy `local.settings.sample.json` to `local.settings.json` and fill `SERVICEBUS_CONNECTION`,
`COSMOSDB_ENDPOINT` and `COSMOSDB_KEY`. `local.settings.json` is ignored by git.

## Deploy

One command builds, creates the missing resources and publishes to the Function App:

```bash
./worker/scripts/deploy-worker.sh
```

The script uses `FUNCTION_APP` (default `poc-carrefour-worker`) and `RESOURCE_GROUP`
(default `poc-carrefour-rg-dev`). You can change them with environment variables. The script
removes `local.settings.json` from the package before the upload, because the keys belong to the
Function App settings and must not go to the storage account.
