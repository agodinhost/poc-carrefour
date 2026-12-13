//package com.gec.carrefour.config;
//
//import static com.gec.commons.XLog.createLogger;
//import static com.gec.commons.XLog.getInstanceId;
//
//import com.azure.cosmos.ConsistencyLevel;
//import com.azure.cosmos.CosmosClient;
//import com.azure.cosmos.CosmosClientBuilder;
//import com.azure.cosmos.CosmosContainer;
//import com.azure.cosmos.CosmosDatabase;
//import com.azure.cosmos.models.CosmosContainerProperties;
//import com.azure.cosmos.models.IndexingMode;
//import com.azure.cosmos.models.IndexingPolicy;
//import com.azure.cosmos.models.ThroughputProperties;
//
////import com.circlek.ngrp.forecourt.health.ServiceState;
//
//import java.util.Objects;
//import org.slf4j.Logger;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
///**
// * Azure Cosmos Db Bean Factory.
// */
//@Configuration(proxyBeanMethods = false)
//public class CosmosDbBeans {
//
//    public final int instanceId;
//    private final Logger log;
//    private final CosmosDbConfig config;
//    //private final ServiceState state;
//
//    //TODO: should be a parameter - Define the maximum throughput for autoscale database (e.g., 4000 RU/s)
//    private static final int AUTOSCALE_MAX_THROUGHPUT = 4000;
//
//    /**
//     * <p>DI Constructor.</p>
//     */
//    public CosmosDbBeans(
//            CosmosDbConfig cosmosDbConfig
//            //, ServiceState cosmosDbState
//    ) {
//        this.instanceId = getInstanceId(CosmosDbBeans.class);
//        this.log = createLogger(CosmosDbBeans.class);
//        this.config = Objects.requireNonNull(cosmosDbConfig, "cosmosDbConfig cannot be null");
//        //this.state = Objects.requireNonNull(cosmosDbState, "cosmosDbState cannot be null");
//        log.info("#{}, cosmosDbConfig={}", instanceId, cosmosDbConfig.instanceId);
//        //log.info("#{}, cosmosDbConfig={}, cosmosDbState={}", instanceId, cosmosDbConfig.instanceId, cosmosDbState.instanceId);
//    }
//
//    @Bean("cosmosDb")
//    public CosmosDatabase cosmosDb() {
//        log.debug("#{}, creating cosmosDb ...", instanceId);
//        //state.setConnecting();
//        final CosmosDatabase database;
//        try (final CosmosClient client = getCosmosClient()) {
//            final var throughput = ThroughputProperties.createAutoscaledThroughput(AUTOSCALE_MAX_THROUGHPUT);
//            client.createDatabaseIfNotExists(config.database, throughput);
//            database = client.getDatabase(config.database);
//        }
//        log.info("#{}, cosmosDb created", instanceId);
//        return database;
//    }
//
//    @Bean("transactionsPK2")
//    public CosmosContainer transactions(
//            CosmosDatabase cosmosDb
//    ) {
//        log.debug("#{}, creating transactions ...", instanceId);
//        final var properties = containerDefaults(
//                config.transactionsContainerName,
//                config.transactionsContainerPartition,
//                config.transactionsContainerTTL
//        );
//        cosmosDb.createContainerIfNotExists(properties);
//
//        final var container = cosmosDb.getContainer(config.transactionsContainerName);
//        log.info("#{}, transactions created", instanceId);
//        return container;
//    }
//
//    @Bean("sites")
//    public CosmosContainer sites(
//            CosmosDatabase cosmosDb
//    ) {
//        log.debug("#{}, creating sites ...", instanceId);
//        final var properties = containerDefaults(
//                config.sitesContainerName,
//                config.sitesContainerPartition,
//                config.sitesContainerTTL
//        );
//        cosmosDb.createContainerIfNotExists(properties);
//        final CosmosContainer container = cosmosDb.getContainer(config.sitesContainerName);
//        log.info("#{}, sites created", instanceId);
//        return container;
//    }
//
//    // ---
//
//    private CosmosContainerProperties containerDefaults(
//            String containerName,
//            String partitionKeyPath,
//            Integer ttl
//    ) {
//        final var properties = new CosmosContainerProperties(
//                containerName,
//                partitionKeyPath
//        );
//
//        /*
//         * Do not create secondary indexes. The IndexingMode.NONE setting only prevents the creation of secondary indexes
//         * on other properties within your documents, which would otherwise be used for efficient querying on those other fields.
//         * It does not disable the core functionality related to the primary key.</p>
//         */
//        final var indexingPolicy = new IndexingPolicy();
//        indexingPolicy.setIndexingMode(IndexingMode.NONE);
//        properties.setIndexingPolicy(indexingPolicy);
//
//        /*
//         * Set the default Time-to-Live for items in this container
//         * If DEFAULT_TTL_IN_SECONDS is null, TTL will be disabled for the container.
//         * If DEFAULT_TTL_IN_SECONDS is -1, items will never expire by default.
//         * If DEFAULT_TTL_IN_SECONDS is a positive integer, items expire after that many seconds.
//         */
//        properties.setDefaultTimeToLiveInSeconds(ttl);
//
//        return properties;
//    }
//
//    /**
//     * <p><b>Optimized  for performance</b>:</p>
//     * <p><b>direct mode</b> - this generally results in lower latency and better performance compared to Gateway mode, which
//     * routes requests through a gateway.</p>
//     * <p><b>consistencyLevel EVENTUAL</b> (CAP) - for the vast majority of event-based applications, Eventual Consistency provides
//     * the optimal balance of performance, availability, and cost.</p>
//     * <p><b>contentResponseOnWrite disabled</b> - this improves the performance of write operations by reducing network
//     * overhead and RU consumption, especially for applications that do not immediately need the full item content back
//     * after a write.</p>
//     *
//     * @see <a href="https://www.ibm.com/think/topics/cap-theorem">What is the CAP theorem?</a>
//     */
//    private CosmosClient getCosmosClient(
//    ) {
//        return new CosmosClientBuilder()
//                .endpoint(config.uri)
//                .key(config.key)
//                /* Direct mode is more resilient to transient network issues than Gateway mode. */
//                /* direct mode is raising errors! */
//                .gatewayMode()
//                .contentResponseOnWriteEnabled(false)
//                .consistencyLevel(ConsistencyLevel.EVENTUAL)
//                .buildClient();
//    }
//}
