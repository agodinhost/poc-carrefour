# worker - Azure Function

Azure Function that listens to the Service Bus topic `lancamentos` and logs each change-feed event.

- Topic trigger: `lancamento-events` (`ServiceBusTopicTrigger`).
- Subscription: `worker-sub` by default (`SERVICEBUS_WORKER_SUBSCRIPTION`).
- The message body is the Lancamento document as JSON. The function reads it with the
  `commons` library (`XJson`, `com.gec.commons.domain.Lancamento`).

## Settings (Function App configuration)

| Name                            | Meaning                                        |
|---------------------------------|------------------------------------------------|
| `SERVICEBUS_CONNECTION`         | Connection string with listen rights.          |
| `SERVICEBUS_TOPIC`              | Topic name. Default `lancamentos`.             |
| `SERVICEBUS_WORKER_SUBSCRIPTION`| Subscription name. Default `worker-sub`.       |

The subscription `worker-sub` must exist on the topic.

## Build and run

```bash
./gradlew :worker:azureFunctionsPackage   # package into worker/build/azure-functions/
cd worker && func start                   # local run, needs local.settings.json
```

Copy `local.settings.sample.json` to `local.settings.json` and fill `SERVICEBUS_CONNECTION`.
`local.settings.json` is ignored by git.
