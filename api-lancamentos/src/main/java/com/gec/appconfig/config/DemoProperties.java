package com.gec.appconfig.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Application settings bound from {@code demo.*}.
 *
 * <p>The same keys exist in every environment, only the source differs:
 * <ul>
 *     <li>{@code local} - {@code application-local.yml}</li>
 *     <li>{@code dev}, {@code hml}, {@code prd} - Azure App Configuration, label = profile name</li>
 * </ul>
 *
 * <p>In Azure the keys are {@code myapp/demo/greeting}, {@code myapp/demo/retry-count},
 * {@code myapp/demo/feature/new-ui} and {@code myapp/demo/feature/banner-text}. The
 * {@code myapp} prefix is trimmed and {@code /} is mapped to {@code .} when the values are
 * loaded, so they bind to this class exactly like the YAML properties do.
 *
 * @param greeting    message returned by the demo endpoint
 * @param retryCount  number of retries, demonstrates a numeric setting
 * @param feature     nested settings, demonstrates a hierarchy
 */
@ConfigurationProperties(prefix = "demo")
public record DemoProperties(String greeting, int retryCount, Feature feature) {

    /**
     * Nested {@code demo.feature.*} settings.
     *
     * @param newUi      whether the new UI is enabled
     * @param bannerText text shown in the banner
     */
    public record Feature(boolean newUi, String bannerText) {
    }
}
