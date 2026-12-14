package com.gec.carrefour.config;

import com.azure.messaging.servicebus.ServiceBusProcessorClient;
import com.azure.messaging.servicebus.administration.ServiceBusAdministrationClient;
import org.slf4j.Logger;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.util.Objects;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

/**
 * <p>Azure Service Bus Bootstrap.
 * <p>Beans Spring podem construir clientes, mas não devem validar, provisionar ou depender da disponibilidade imediata de
 * recursos externos. Todo bootstrap de infraestrutura deve ocorrer fora do ciclo de criação dos beans.
 * <p><p>local:
 *     <ol>aplicação cria topic/subscription se necessário.</ol>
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
    private final ObjectProvider<ServiceBusProcessorClient> processorProvider;
    private ServiceBusProcessorClient processor;

    /**
     * <p>DI Constructor.</p>
     */
    public ServiceBusBootstrap(
            ServiceBusConfig config,
            ObjectProvider<ServiceBusAdministrationClient> adminProvider,
            ObjectProvider<ServiceBusProcessorClient> processorProvider
    ) {
        this.instanceId = getInstanceId(ServiceBusBootstrap.class);
        this.log = createLogger(ServiceBusBootstrap.class);
        this.config = Objects.requireNonNull(config, "config cannot be null");
        this.adminProvider = Objects.requireNonNull(adminProvider, "adminProvider cannot be null");
        this.processorProvider = Objects.requireNonNull(processorProvider, "processorProvider cannot be null");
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
            log.warn("#{}, service bus not configured: connectionString, topic and subscription are required.", instanceId);
            return;
        }

        /* ONLY for local use! (ALWAYS false on dev, hml and prd) */
        if (config.createIfNotExists) {
            createResources();
        }

        startProcessor();
    }

    private void createResources() {
        try {
            final var admin = adminProvider.getObject();

            log.info("#{}, creating Service Bus Topic '{}' ... ", instanceId, config.topic);
            if (!admin.getTopicExists(config.topic)) {
                admin.createTopic(config.topic);
            }

            log.info("#{}, creating Service Bus Subscription '{}/{}' ... ", instanceId, config.topic, config.subscription);
            if (!admin.getSubscriptionExists(config.topic, config.subscription)) {
                admin.createSubscription(config.topic, config.subscription);
            }

            log.info("#{}, Service Bus Topic '{}' and Subscription '{}' created.", instanceId, config.topic, config.subscription);
        } catch (RuntimeException e) {
            log.error("#{}, Service Bus resources could not be created: {}", instanceId, e.getMessage(), e);
        }
    }

    private void startProcessor() {
        try {
            processor = processorProvider.getObject();
            processor.start();
            log.info("#{}, Service Bus processor started on '{}/{}'.", instanceId, config.topic, config.subscription);
        } catch (RuntimeException e) {
            /* A Service Bus problem must never stop the application. */
            log.error("#{}, Service Bus processor could not start: {}", instanceId, e.getMessage(), e);
        }
    }

    @PreDestroy
    public void onShutdown() {
        if (processor == null) return;

        log.info("#{}, stopping Service Bus processor ... ", instanceId);
        try {
            processor.stop();
            processor.close();
        } catch (RuntimeException e) {
            log.warn("#{}, Service Bus processor could not stop: {}", instanceId, e.getMessage());
        }
        log.info("#{}, Service Bus processor stopped.", instanceId);
    }
}
