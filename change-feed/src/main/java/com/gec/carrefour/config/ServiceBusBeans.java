package com.gec.carrefour.config;

import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusErrorContext;
import com.azure.messaging.servicebus.ServiceBusProcessorClient;
import com.azure.messaging.servicebus.ServiceBusReceivedMessageContext;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.azure.messaging.servicebus.administration.ServiceBusAdministrationClient;
import com.azure.messaging.servicebus.administration.ServiceBusAdministrationClientBuilder;
import org.slf4j.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.util.Objects;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

/**
 * <p>Azure Service Bus Beans.
 * <p>Beans Spring podem construir clientes, mas não devem validar, provisionar ou depender da disponibilidade imediata de
 * recursos externos. Todo bootstrap de infraestrutura deve ocorrer fora do ciclo de criação dos beans.
 * <p><p>dev/hml/prd:
 *     <ol>infraestrutura cria namespace/topic/subscription.</ol>
 *     <ol>aplicação apenas usa.</ol>
 * <p><p>local:
 *     <ol>aplicação cria topic/subscription se necessário.</ol>
 */
@Configuration(proxyBeanMethods = false)
public class ServiceBusBeans {

    public final int instanceId;
    private final Logger log;
    private final ServiceBusConfig config;

    /**
     * <p>DI Constructor.</p>
     */
    public ServiceBusBeans(ServiceBusConfig serviceBusConfig) {
        this.instanceId = getInstanceId(ServiceBusBeans.class);
        this.log = createLogger(ServiceBusBeans.class);
        this.config = Objects.requireNonNull(serviceBusConfig, "serviceBusConfig cannot be null");
        log.info("#{}, serviceBusConfig={}", instanceId, serviceBusConfig.instanceId);
    }

    /**
     * Sender of the configured topic, used to publish messages. Creating a sender does not connect.
     *
     * <p>In SDK 7.19 the client has no shared reference: the builder creates the sender directly.</p>
     */
    @Bean("serviceBusSender")
    @Lazy
    public ServiceBusSenderClient serviceBusSender() {
        final var name = config.topic;
        log.debug("#{}, getting service bus sender for topic {} ...", instanceId, name);
        final var sender = new ServiceBusClientBuilder()
                .connectionString(config.connectionString)
                .sender()
                .topicName(name)
                .buildClient();
        log.debug("#{}, service bus sender for topic {} resolved.", instanceId, name);
        return sender;
    }

    /**
     * Processor of the configured topic/subscription. It receives the messages of this application.
     * The processor is not started here: {@link ServiceBusBootstrap} starts and stops it.
     */
    @Bean("serviceBusProcessor")
    @Lazy
    public ServiceBusProcessorClient serviceBusProcessor() {
        final var topic = config.topic;
        final var subscription = config.subscription;
        log.debug("#{}, getting service bus processor for {}/{} ...", instanceId, topic, subscription);
        final var processor = new ServiceBusClientBuilder()
                .connectionString(config.connectionString)
                .processor()
                .topicName(topic)
                .subscriptionName(subscription)
                .maxConcurrentCalls(config.maxConcurrentCalls)
                .processMessage(this::onMessage)
                .processError(this::onError)
                .buildProcessorClient();
        log.debug("#{}, service bus processor for {}/{} resolved.", instanceId, topic, subscription);
        return processor;
    }

    /**
     * Administration client, used to create topic/subscription in the local profile.
     */
    @Bean("serviceBusAdministrationClient")
    @Lazy
    public ServiceBusAdministrationClient serviceBusAdministrationClient() {
        log.debug("#{}, getting service bus administration client reference ...", instanceId);
        final var client = new ServiceBusAdministrationClientBuilder()
                .connectionString(config.connectionString)
                .buildClient();
        log.debug("#{}, service bus administration client reference resolved.", instanceId);
        return client;
    }

    /**
     * Logs the received message and completes it.
     */
    private void onMessage(ServiceBusReceivedMessageContext context) {
        final var message = context.getMessage();
        log.info(
                "#{}, message received: id={}, subject={}, body={}",
                instanceId,
                message.getMessageId(),
                message.getSubject(),
                message.getBody().toString()
        );
    }

    /**
     * Logs the error and keeps the processor running.
     */
    private void onError(ServiceBusErrorContext context) {
        log.error(
                "#{}, message error: entity={}, error={}",
                instanceId,
                context.getEntityPath(),
                context.getException() == null ? "unknown" : context.getException().getMessage()
        );
    }
}
