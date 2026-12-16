package com.gec.carrefour.config;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import com.azure.cosmos.ConsistencyLevel;
import com.azure.cosmos.CosmosAsyncClient;
import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosClientBuilder;
import org.slf4j.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.util.Objects;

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
public class CosmosDbBeans {

    public final int instanceId;
    private final Logger log;
    private final CosmosDbConfig config;

    /**
     * <p>DI Constructor.</p>
     */
    public CosmosDbBeans(CosmosDbConfig cosmosDbConfig) {
        this.instanceId = getInstanceId(CosmosDbBeans.class);
        this.log = createLogger(CosmosDbBeans.class);
        this.config = Objects.requireNonNull(cosmosDbConfig, "cosmosDbConfig cannot be null");
        log.info("#{}, cosmosDbConfig={}", instanceId, cosmosDbConfig.instanceId);
    }

    /**
     * CosmosDb Client, used by the local bootstrap to create the database and the leases container.
     *
     * <p><b>contentResponseOnWrite disabled</b> - this improves the performance of write operations by reducing network
     * overhead and RU consumption, especially for applications that do not immediately need the full item content back
     * after a write.</p>
     */
    @Bean("cosmosClient")
    @Lazy
    public CosmosClient cosmosClient() {
        log.debug("#{}, getting cosmos client reference ...", instanceId);
        final var client = new CosmosClientBuilder()
                .endpoint(config.endpoint)
                .key(config.key)
                /* direct mode is raising errors! */
                .gatewayMode()
                .contentResponseOnWriteEnabled(false)
                .consistencyLevel(ConsistencyLevel.EVENTUAL)
                .buildClient();
        log.debug("#{}, cosmos client reference resolved.", instanceId);
        return client;
    }

    /**
     * CosmosDb Async Client, used by the Change Feed processor.
     *
     * <p>The change feed API exists only on the async container, so the application keeps one extra
     * client next to {@link #cosmosClient()}.</p>
     *
     * <p><b>contentResponseOnWrite enabled</b> - the Change Feed processor writes and updates leases in the
     * leases container. It rejects a lease client with content response on write disabled with the error
     * "leaseClient: content response on write setting must be enabled", so this client must keep it on.</p>
     */
    @Bean("cosmosAsyncClient")
    @Lazy
    public CosmosAsyncClient cosmosAsyncClient() {
        log.debug("#{}, getting cosmos async client reference ...", instanceId);
        final var client = new CosmosClientBuilder()
                .endpoint(config.endpoint)
                .key(config.key)
                /* direct mode is raising errors! */
                .gatewayMode()
                /* required by the change feed processor lease client */
                .contentResponseOnWriteEnabled(true)
                .consistencyLevel(ConsistencyLevel.EVENTUAL)
                .buildAsyncClient();
        log.debug("#{}, cosmos async client reference resolved.", instanceId);
        return client;
    }
}
