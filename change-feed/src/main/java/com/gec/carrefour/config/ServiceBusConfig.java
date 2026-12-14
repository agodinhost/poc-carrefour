package com.gec.carrefour.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;
import static com.gec.commons.XString.mask;

/**
 * <p>Azure Service Bus configuration.
 * <p>Property names are the same in application-local.yml and in the Azure App Configuration
 * store used by dev/hml/prd, so the code does not change between profiles.
 */
@ConfigurationProperties(prefix = "servicebus")
public class ServiceBusConfig {

    public final int instanceId;
    public final String connectionString;
    public final String topic;
    public final String subscription;
    public final boolean createIfNotExists;
    public final boolean enabled;
    public final int maxConcurrentCalls;

    /**
     * <p>DI Constructor.</p>
     */
    public ServiceBusConfig(
            @DefaultValue("")
            String connectionString,
            @DefaultValue("")
            String topic,
            @DefaultValue("")
            String subscription,
            @DefaultValue("false")
            Boolean createIfNotExists,
            @DefaultValue("true")
            Boolean enabled,
            @DefaultValue("1")
            int maxConcurrentCalls
    ) {
        this.connectionString = connectionString;
        this.topic = topic;
        this.subscription = subscription;
        this.createIfNotExists = createIfNotExists;
        this.enabled = enabled;
        this.maxConcurrentCalls = maxConcurrentCalls;

        this.instanceId = getInstanceId(ServiceBusConfig.class);
        final var log = createLogger(ServiceBusConfig.class);
        log.debug("#{}, === begin", instanceId);
        /* Keep the key secret: show only the start of the connection string. */
        log.info("#{}, connectionString={}", instanceId, mask(connectionString, 24));
        log.info("#{}, topic={}", instanceId, topic);
        log.info("#{}, subscription={}", instanceId, subscription);
        log.info("#{}, createIfNotExists={}", instanceId, createIfNotExists);
        log.info("#{}, enabled={}", instanceId, enabled);
        log.info("#{}, maxConcurrentCalls={}", instanceId, maxConcurrentCalls);
        log.debug("#{}, === end", instanceId);
    }

    /**
     * <p>True when the connection string and the topic/subscription names are present.</p>
     */
    public boolean isConfigured() {
        return !connectionString.isBlank() && !topic.isBlank() && !subscription.isBlank();
    }
}
