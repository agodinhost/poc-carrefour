package com.gec.carrefour.config;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import com.azure.spring.cloud.feature.management.FeatureManager;
import org.slf4j.Logger;
import org.springframework.context.annotation.Configuration;

import java.util.Objects;

@Configuration(proxyBeanMethods = false)
public class FeatureFlags {

    public final int instanceId;
    private final Logger log;
    private final FeatureManager featureManager;

    /**
     * <p>Feature Flags list.</p>
     */
    private static final String FEAT_CACHE_ENABLED = "cache.enabled";

    /**
     * <p>DI Constructor.</p>
     */
    public FeatureFlags(
            FeatureManager featureManager
    ) {
        this.instanceId = getInstanceId(FeatureFlags.class);
        this.log = createLogger(FeatureFlags.class);
        this.featureManager = Objects.requireNonNull(featureManager, "featureManager cannot be null");
        log.info("#{}", instanceId);
    }

    /**
     * <p>Cache enabled?</p>
     */
    public boolean isCacheEnabled() {
        final boolean enabled = Boolean.TRUE.equals(
                featureManager.isEnabledAsync(FEAT_CACHE_ENABLED).block()
        );
        log.info("#{}, isCacheEnabled={}", instanceId, enabled);
        return enabled;
    }
}
