package com.gec.carrefour.config;

import com.azure.cosmos.*;
import com.azure.spring.data.cosmos.config.AbstractCosmosConfiguration;
import org.slf4j.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

//import com.circlek.ngrp.forecourt.health.ServiceState;

/**
 * <p>Azure Cosmos Db Beans.
 * <p>Beans Spring podem construir clientes, mas não devem validar, provisionar ou depender da disponibilidade imediata de
 * recursos externos. Todo bootstrap de infraestrutura deve ocorrer fora do ciclo de criação dos beans.
 * <p><p>dev/hml/prd:
 *     <ol>infraestrutura cria database/container.</ol>
 *     <ol>aplicação apenas usa.</ol>
 * <p><p>local:
 *     <ol>aplicação cria database/container se necessário.</ol>
 */
@Configuration(proxyBeanMethods = false)
public class CosmosDbBeans extends AbstractCosmosConfiguration {

    public final int instanceId;
    private final Logger log;
    private final CosmosDbConfig config;
    //private final ServiceState state;

    /**
     * <p>DI Constructor.</p>
     */
    public CosmosDbBeans(
            CosmosDbConfig cosmosDbConfig
            //, ServiceState cosmosDbState
    ) {
        this.instanceId = getInstanceId(CosmosDbBeans.class);
        this.log = createLogger(CosmosDbBeans.class);
        this.config = Objects.requireNonNull(cosmosDbConfig, "cosmosDbConfig cannot be null");
        //this.state = Objects.requireNonNull(cosmosDbState, "cosmosDbState cannot be null");
        log.info("#{}, cosmosDbConfig={}", instanceId, cosmosDbConfig.instanceId);
        //log.info("#{}, cosmosDbConfig={}, cosmosDbState={}", instanceId, cosmosDbConfig.instanceId, cosmosDbState.instanceId);
    }

    /**
     * Database name used by the Spring Data Cosmos repositories.
     */
    @Override
    protected String getDatabaseName() {
        return config.database;
    }

    /**
     * Document classes live in the repository package, so the mapping context scans it.
     */
    @Override
    protected Collection<String> getMappingBasePackages() {
        return List.of("com.gec.carrefour.repository");
    }

    /**
     * Spring Data Cosmos builds its own async client from this builder, and that client backs the
     * CosmosTemplate used by the repositories. Creating a client does not connect to Cosmos DB.
     *
     * @see #cosmosClient()
     */
    @Bean("cosmosClientBuilder")
    @Lazy
    public CosmosClientBuilder cosmosClientBuilder() {
        log.debug("#{}, getting cosmos client builder ...", instanceId);
        return new CosmosClientBuilder()
                .endpoint(config.endpoint)
                .key(config.key)
                .gatewayMode()
                .contentResponseOnWriteEnabled(false)
                .consistencyLevel(ConsistencyLevel.EVENTUAL);
    }

    /**
     * CosmosDb Client, reused in the whole application.
     *
     * <p><b>Optimized  for performance</b>:</p>
     * <p><b>direct mode</b> - this generally results in lower latency and better performance compared to Gateway mode, which
     * routes requests through a gateway.</p>
     * <p><b>consistencyLevel EVENTUAL</b> (CAP) - for the vast majority of event-based applications, Eventual Consistency provides
     * the optimal balance of performance, availability, and cost.</p>
     * <p><b>contentResponseOnWrite disabled</b> - this improves the performance of write operations by reducing network
     * overhead and RU consumption, especially for applications that do not immediately need the full item content back
     * after a write.</p>
     *
     * @see <a href="https://www.ibm.com/think/topics/cap-theorem">What is the CAP theorem?</a>
     */
    @Bean("cosmosClient")
    @Lazy
    public CosmosClient cosmosClient() {
        log.debug("#{}, getting cosmos client reference ...", instanceId);
        final var client = new CosmosClientBuilder()
                .endpoint(config.endpoint)
                .key(config.key)
                /* Direct mode is more resilient to transient network issues than Gateway mode. */
                /* direct mode is raising errors! */
                .gatewayMode()
                .contentResponseOnWriteEnabled(false)
                .consistencyLevel(ConsistencyLevel.EVENTUAL)
                .buildClient();
        log.debug("#{}, getting cosmos client reference resolved.", instanceId);
        return client;
    }

    /**
     * CosmosDb Async Client, used by the Change Feed processor.
     *
     * <p>The change feed API exists only on the async container, so the application keeps one extra
     * client with the same settings as {@link #cosmosClient()}.</p>
     */
    @Bean("cosmosAsyncClient")
    @Lazy
    public CosmosAsyncClient cosmosAsyncClient() {
        log.debug("#{}, getting cosmos async client reference ...", instanceId);
        final var client = new CosmosClientBuilder()
                .endpoint(config.endpoint)
                .key(config.key)
                .gatewayMode()
                .contentResponseOnWriteEnabled(false)
                .consistencyLevel(ConsistencyLevel.EVENTUAL)
                .buildAsyncClient();
        log.debug("#{}, cosmos async client reference resolved.", instanceId);
        return client;
    }

    /**
     * Just get the database handler, do not create ANYTHING!.
     */
    @Bean("cosmosDatabase")
    @Lazy
    public CosmosDatabase cosmosDatabase(
            CosmosClient cosmosClient
    ) {
        log.debug("#{}, getting cosmos database reference ...", instanceId);
        final var database = cosmosClient.getDatabase(config.database);
        log.debug("#{}, cosmos database reference resolved.", instanceId);
        return database;
    }

    /**
     * Just get the container handler, do not create ANYTHING!.
     */
    @Bean("lancamentos")
    @Lazy
    public CosmosContainer lancamentos(
            CosmosDatabase cosmosDatabase
    ) {
        final var name = config.lancamentos.container;
        log.debug("#{}, getting cosmos container {} reference ...", instanceId, name);
        final var container = cosmosDatabase.getContainer(name);
        log.debug("#{}, cosmos container {} reference resolved.", instanceId, name);
        return container;
    }

    /**
     * Just get the container handler, do not create ANYTHING!.
     */
    @Bean("saldosDiarios")
    @Lazy
    public CosmosContainer saldosDiarios(
            CosmosDatabase cosmosDatabase
    ) {
        final var name = config.saldosDiarios.container;
        log.debug("#{}, getting cosmos container {} reference ...", instanceId, name);
        final var container = cosmosDatabase.getContainer(name);
        log.debug("#{}, cosmos container {} reference resolved.", instanceId, name);
        return container;
    }
}
