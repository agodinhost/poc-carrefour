package com.gec.carrefour.config;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.IndexingMode;
import com.azure.cosmos.models.IndexingPolicy;
import com.azure.cosmos.models.ThroughputProperties;
import org.slf4j.Logger;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.util.Objects;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

/**
 * <p>Local Azure Cosmos Db Beans.
 * <p>Beans Spring podem construir clientes, mas não devem validar, provisionar ou depender da disponibilidade imediata de
 * recursos externos. Todo bootstrap de infraestrutura deve ocorrer fora do ciclo de criação dos beans.
 * <p><p>local:
 *     <ol>aplicação cria database/container se necessário.</ol>
 * <p><p>dev/hml/prd:
 *     <ol>infraestrutura cria database/container.</ol>
 *     <ol>aplicação apenas usa.</ol>
 * <p><p>local -> testContainer.
 */
@Component
@Profile("local")
public class CosmosDbBootstrap {

    public final int instanceId;
    private final Logger log;
    private final CosmosDbConfig config;
    private final ObjectProvider<CosmosClient> clientProvider;
    //private final ServiceState state;

    /**
     * <p>DI Constructor.</p>
     */
    public CosmosDbBootstrap(
            CosmosDbConfig config,
            ObjectProvider<CosmosClient> clientProvider
    ) {
        this.instanceId = getInstanceId(CosmosDbBootstrap.class);
        this.log = createLogger(CosmosDbBootstrap.class);
        this.config = Objects.requireNonNull(config, "config cannot be null");
        this.clientProvider = Objects.requireNonNull(clientProvider, "clientProvider cannot be null");
        log.info("#{}, cosmosDbConfig={}", instanceId, config.instanceId);
    }

    /**
     * último evento do ciclo de startup do Spring Boot.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        if (!config.createIfNotExists) return;

        log.info("creating CosmosDb Database '{}' ... ", config.database);
        final var throughput = ThroughputProperties.createAutoscaledThroughput(config.autoscaleMaxThroughput);
        final var client = clientProvider.getObject();
        final var response = client.createDatabaseIfNotExists(config.database, throughput);
        final var database = client.getDatabase(config.database);
        log.info("#{}, CosmosDb Database '{}' created.", instanceId, config.database);

        log.info("creating CosmosDb Container '{}' ... ", config.lancamentos.container);
        final var defsLancamentos = containerDefaults(
                config.lancamentos.container,
                config.lancamentos.partition,
                config.lancamentos.ttl
        );
        database.createContainerIfNotExists(defsLancamentos);
        log.info("CosmosDb Container '{}' created.", config.lancamentos.container);

        log.info("creating CosmosDb Container '{}' ... ", config.saldosDiarios.container);
        final var defsSaldosDiarios = containerDefaults(
                config.saldosDiarios.container,
                config.saldosDiarios.partition,
                config.saldosDiarios.ttl
        );
        database.createContainerIfNotExists(defsSaldosDiarios);
        log.info("CosmosDb Container '{}' created.", config.saldosDiarios.container);

        /* Containers de leases do Change Feed: chave de partição '/id' e sem TTL. */
        createLeasesContainer(database, config.lancamentos.leases);
        createLeasesContainer(database, config.saldosDiarios.leases);
    }

    private void createLeasesContainer(
            CosmosDatabase database,
            String leaseContainerName
    ) {
        if (leaseContainerName == null || leaseContainerName.isBlank()) return;

        log.info("creating CosmosDb Container '{}' ... ", leaseContainerName);
        database.createContainerIfNotExists(containerDefaults(leaseContainerName, "/id", null));
        log.info("CosmosDb Container '{}' created.", leaseContainerName);
    }

    @PreDestroy
    public void onShutdown() {
        if (!config.createIfNotExists) return;

        log.info("dropping cosmos db database and containers ... ");
        // ...
        log.info("cosmos db cleaned up.");
    }

    private CosmosContainerProperties containerDefaults(
            String containerName,
            String partitionKeyPath,
            Integer ttl
    ) {
        final var properties = new CosmosContainerProperties(
                containerName,
                partitionKeyPath
        );

        /*
         * Do not create secondary indexes. The IndexingMode.NONE setting only prevents the creation of secondary indexes
         * on other properties within your documents, which would otherwise be used for efficient querying on those other fields.
         * It does not disable the core functionality related to the primary key.</p>
         */
        final var indexingPolicy = new IndexingPolicy();
        indexingPolicy.setIndexingMode(IndexingMode.NONE);
        properties.setIndexingPolicy(indexingPolicy);

        /*
         * Set the default Time-to-Live for items in this container
         * If DEFAULT_TTL_IN_SECONDS is null, TTL will be disabled for the container.
         * If DEFAULT_TTL_IN_SECONDS is -1, items will never expire by default.
         * If DEFAULT_TTL_IN_SECONDS is a positive integer, items expire after that many seconds.
         */
        properties.setDefaultTimeToLiveInSeconds(ttl);

        return properties;
    }
}