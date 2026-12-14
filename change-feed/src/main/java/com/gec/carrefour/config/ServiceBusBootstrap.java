package com.gec.carrefour.config;

import com.azure.messaging.servicebus.administration.ServiceBusAdministrationClient;
import org.slf4j.Logger;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

/**
 * <p>Azure Service Bus Bootstrap.
 * <p>Beans Spring podem construir clientes, mas não devem validar, provisionar ou depender da disponibilidade imediata de
 * recursos externos. Todo bootstrap de infraestrutura deve ocorrer fora do ciclo de criação dos beans.
 * <p><p>local:
 *     <ol>aplicação cria o topic se necessário.</ol>
 * <p><p>dev/hml/prd:
 *     <ol>infraestrutura cria topic/subscription.</ol>
 *     <ol>aplicação apenas usa.</ol>
 */
@Component
public class ServiceBusBootstrap {

    public final int instanceId;
    private final Logger log;
    private final ServiceBusConfig config;
    private final ObjectProvider<ServiceBusAdministrationClient> adminProvider;

    /**
     * <p>DI Constructor.</p>
     */
    public ServiceBusBootstrap(
            ServiceBusConfig config,
            ObjectProvider<ServiceBusAdministrationClient> adminProvider
    ) {
        this.instanceId = getInstanceId(ServiceBusBootstrap.class);
        this.log = createLogger(ServiceBusBootstrap.class);
        this.config = Objects.requireNonNull(config, "config cannot be null");
        this.adminProvider = Objects.requireNonNull(adminProvider, "adminProvider cannot be null");
        log.info("#{}, serviceBusConfig={}", instanceId, config.instanceId);
    }

    /**
     * último evento do ciclo de startup do Spring Boot.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        if (!config.enabled) {
            log.info("#{}, service bus disabled, nothing to do.", instanceId);
            return;
        }
        if (!config.isConfigured()) {
            log.warn("#{}, service bus not configured: connectionString and topic are required.", instanceId);
            return;
        }

        /* ONLY for local use! (ALWAYS false on dev, hml and prd) */
        if (config.createIfNotExists) {
            createResources();
        }
    }

    private void createResources() {
        try {
            final var admin = adminProvider.getObject();

            log.info("#{}, creating Service Bus Topic '{}' ... ", instanceId, config.topic);
            if (!admin.getTopicExists(config.topic)) {
                admin.createTopic(config.topic);
            }
            log.info("#{}, Service Bus Topic '{}' ready.", instanceId, config.topic);
        } catch (RuntimeException e) {
            log.error("#{}, Service Bus resources could not be created: {}", instanceId, e.getMessage(), e);
        }
    }
}
