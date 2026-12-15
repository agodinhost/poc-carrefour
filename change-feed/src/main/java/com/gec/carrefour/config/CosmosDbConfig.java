package com.gec.carrefour.config;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * <p>Azure Cosmos DB configuration.
 * <p>Only the 'Lancamentos' container is used: the change feed reads it and the leases container
 * keeps the read position.
 */
@ConfigurationProperties(prefix = "cosmosdb")
public class CosmosDbConfig {

    public final int instanceId;
    public final String database;
    public final String key;
    public final String endpoint;
    public final int autoscaleMaxThroughput;
    public final boolean createIfNotExists;
    public final ContainerConfig lancamentos;

    /**
     * <p>DI Constructor.</p>
     */
    public CosmosDbConfig(
            @DefaultValue("API-Lancamentos")
            String database,
            String key,
            String endpoint,
            @DefaultValue("4000")
            int autoscaleMaxThroughput,
            @DefaultValue("false")
            Boolean createIfNotExists,
            Containers containers
    ) {
        this.database = database;
        this.key = key;
        this.endpoint = endpoint;
        this.autoscaleMaxThroughput = autoscaleMaxThroughput;
        this.createIfNotExists = createIfNotExists;
        this.lancamentos = containers.lancamentos;

        this.instanceId = getInstanceId(CosmosDbConfig.class);
        final var log = createLogger(CosmosDbConfig.class);
        log.debug("#{}, === begin", instanceId);
        log.info("#{}, database={}", instanceId, database);
        log.info("#{}, endpoint={}", instanceId, endpoint);
        log.info("#{}, autoscaleMaxThroughput={}", instanceId, autoscaleMaxThroughput);
        log.info("#{}, createIfNotExists={}", instanceId, createIfNotExists);
        log.info("#{}, lancamentos.container={}", instanceId, lancamentos.container);
        log.info("#{}, lancamentos.partition={}", instanceId, lancamentos.partition);
        log.info("#{}, lancamentos.ttl={}", instanceId, lancamentos.ttl);
        log.info("#{}, lancamentos.leases={}", instanceId, lancamentos.leases);
        log.info("#{}, lancamentos.hostname={}", instanceId, lancamentos.hostname);
        log.debug("#{}, === end", instanceId);
    }

    public static class Containers {
        public final ContainerConfig lancamentos;

        public Containers(
                ContainerConfig lancamentos
        ) {
            this.lancamentos = lancamentos;
        }
    }

    public static class ContainerConfig {
        public final String container;
        public final String partition;
        public final Integer ttl;
        public final String leases;
        public final String hostname;

        public ContainerConfig(
                String container,
                String partition,
                Integer ttl,
                String leases,
                String hostname
        ) {
            this.container = container;
            this.partition = partition;
            this.ttl = ttl;
            this.leases = leases;
            this.hostname = hostname;
        }
    }
}
