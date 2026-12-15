package com.gec.worker;

/**
 * <p>Cosmos DB settings read from the Function App settings (environment variables).
 * <p><p>Values:
 *     <ol>{@code COSMOSDB_CONNECTION} - full connection string; used when it is not blank.</ol>
 *     <ol>{@code COSMOSDB_ENDPOINT} - account endpoint, used with {@code COSMOSDB_KEY}.</ol>
 *     <ol>{@code COSMOSDB_KEY} - account key, used with {@code COSMOSDB_ENDPOINT}.</ol>
 *     <ol>{@code COSMOSDB_DATABASE} - database name, default 'API-Lancamentos'.</ol>
 *     <ol>{@code COSMOSDB_SALDOS_CONTAINER} - saldo container, default 'SaldosDiarios'.</ol>
 */
final class CosmosDbSettings {

    /**
     * Database that holds the Lancamentos and SaldosDiarios containers.
     */
    static final String DEFAULT_DATABASE = "API-Lancamentos";

    /**
     * Container with the daily consolidated balance (Read Side).
     */
    static final String DEFAULT_SALDO_CONTAINER = "SaldosDiarios";

    final String connectionString;
    final String endpoint;
    final String key;
    final String database;
    final String saldoContainer;

    CosmosDbSettings(
            String connectionString,
            String endpoint,
            String key,
            String database,
            String saldoContainer
    ) {
        this.connectionString = clean(connectionString);
        this.endpoint = clean(endpoint);
        this.key = clean(key);
        this.database = (database == null || database.isBlank()) ? DEFAULT_DATABASE : database.trim();
        this.saldoContainer = (saldoContainer == null || saldoContainer.isBlank()) ?
                DEFAULT_SALDO_CONTAINER :
                saldoContainer.trim();
    }

    /**
     * Reads the settings of the Function App environment.
     *
     * @return the settings with the environment values or the defaults.
     */
    static CosmosDbSettings fromEnvironment() {
        return new CosmosDbSettings(
                System.getenv("COSMOSDB_CONNECTION"),
                System.getenv("COSMOSDB_ENDPOINT"),
                System.getenv("COSMOSDB_KEY"),
                System.getenv("COSMOSDB_DATABASE"),
                System.getenv("COSMOSDB_SALDOS_CONTAINER")
        );
    }

    /**
     * @return true when a connection string or an endpoint with a key is present.
     */
    boolean isConfigured() {
        return accountEndpoint() != null && accountKey() != null;
    }

    /**
     * Account endpoint. A value of {@code COSMOSDB_ENDPOINT} wins; otherwise the endpoint comes from
     * the 'AccountEndpoint' pair of the connection string.
     *
     * @return the endpoint, or null when it is missing.
     */
    String accountEndpoint() {
        return endpoint != null ? endpoint : partOfConnectionString("AccountEndpoint");
    }

    /**
     * Account key. A value of {@code COSMOSDB_KEY} wins; otherwise the key comes from the
     * 'AccountKey' pair of the connection string.
     *
     * @return the key, or null when it is missing.
     */
    String accountKey() {
        return key != null ? key : partOfConnectionString("AccountKey");
    }

    /**
     * Reads one pair of the connection string, e.g. 'AccountEndpoint=https://...;AccountKey=...;'.
     */
    private String partOfConnectionString(String name) {
        if (connectionString == null) {
            return null;
        }
        for (final var pair : connectionString.split(";")) {
            final var separator = pair.indexOf('=');
            if (separator <= 0) {
                continue;
            }
            final var pairName = pair.substring(0, separator).trim();
            if (name.equalsIgnoreCase(pairName)) {
                final var value = pair.substring(separator + 1).trim();
                return value.isEmpty() ? null : value;
            }
        }
        return null;
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        final var trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Override
    public String toString() {
        return "CosmosDbSettings{database='" + database +
                "', saldoContainer='" + saldoContainer +
                "', endpoint='" + accountEndpoint() + "'}";
    }
}
