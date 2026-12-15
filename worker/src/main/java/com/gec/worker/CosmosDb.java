package com.gec.worker;

import com.azure.cosmos.ConsistencyLevel;
import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosContainer;

/**
 * <p>Single Cosmos DB client of the Function App.
 * <p>The client is built on the first event and kept for the life of the worker host: the SDK pools
 * connections internally, so the function must not create one client per invocation.
 */
final class CosmosDb {

    private static final Object LOCK = new Object();

    private static volatile CosmosDb instance;

    final CosmosDbSettings settings;
    private final CosmosClient client;
    private final CosmosContainer saldosContainer;

    private CosmosDb(CosmosDbSettings settings) {
        this.settings = settings;
        /* The SDK builder does not accept a connection string: endpoint and key are set apart. */
        this.client = new CosmosClientBuilder()
                .endpoint(settings.accountEndpoint())
                .key(settings.accountKey())
                .consistencyLevel(ConsistencyLevel.SESSION)
                .buildClient();
        this.saldosContainer = client
                .getDatabase(settings.database)
                .getContainer(settings.saldoContainer);
    }

    /**
     * @return the shared instance, built from the environment on the first call.
     */
    static CosmosDb get() {
        var current = instance;
        if (current == null) {
            synchronized (LOCK) {
                current = instance;
                if (current == null) {
                    final var settings = CosmosDbSettings.fromEnvironment();
                    if (!settings.isConfigured()) {
                        throw new IllegalStateException(
                                "Cosmos DB is not configured: set COSMOSDB_CONNECTION or COSMOSDB_ENDPOINT + COSMOSDB_KEY.");
                    }
                    current = new CosmosDb(settings);
                    instance = current;
                }
            }
        }
        return current;
    }

    /**
     * @return the container that keeps the daily consolidated balance.
     */
    CosmosContainer saldosContainer() {
        return saldosContainer;
    }

    /**
     * @return the account client, closed only when the host shuts down.
     */
    CosmosClient client() {
        return client;
    }
}
