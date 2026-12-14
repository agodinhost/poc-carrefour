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
 * <p>The application only publishes to the topic. The worker function owns the subscription.
 */
@ConfigurationProperties(prefix = "servicebus")
public class ServiceBusConfig {

    public final int instanceId;

    public final String connectionString;
    public final String endpoint;
    public final String key;
    public final String keyName;
    public final String topic;
    public final String subscription;
    public final boolean enabled;
    public final boolean create;

    /**
     * <p>DI Constructor.</p>
     */
    public ServiceBusConfig(
            @DefaultValue("")
            String connectionString,
            @DefaultValue("")
            String endpoint,
            @DefaultValue("")
            String key,
            @DefaultValue("RootManageSharedAccessKey")
            String keyName,
            @DefaultValue("")
            String topic,
            @DefaultValue("")
            String subscription,
            @DefaultValue("true")
            Boolean enabled,
            @DefaultValue("false")
            Boolean create
    ) {
        this.connectionString = connectionString;
        this.endpoint = endpoint;
        this.keyName = keyName;
        this.key = key;
        this.topic = topic;
        this.subscription = subscription;
        this.enabled = enabled;
        this.create = create;

        this.instanceId = getInstanceId(ServiceBusConfig.class);
        final var log = createLogger(ServiceBusConfig.class);
        log.debug("#{}, === begin", instanceId);
        log.info("#{}, connectionString={}", instanceId, mask(connectionString, 24));
        log.info("#{}, endpoint={}", instanceId, endpoint);
        log.info("#{}, key={}", instanceId, mask(key, 24));
        log.info("#{}, keyName={}", instanceId, keyName);
        log.info("#{}, topic={}", instanceId, topic);
        log.info("#{}, subscription={}", instanceId, subscription);
        log.info("#{}, enabled={}", instanceId, enabled);
        log.info("#{}, create={}", instanceId, create);
        log.debug("#{}, === end", instanceId);
    }

    /**
     * <p>True when the connection string and the topic name are present.</p>
     */
    public boolean isConfigured() {
        return (!connectionString.isBlank() || !endpoint.isBlank()) && !topic.isBlank();
    }
}
