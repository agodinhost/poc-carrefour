package com.gec.appconfig.web;

import java.util.List;

import com.gec.appconfig.config.DemoProperties;
import org.springframework.boot.context.properties.source.ConfigurationProperty;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;
import org.springframework.boot.context.properties.source.ConfigurationPropertySource;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.origin.Origin;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the bound configuration so you can see, at runtime, which profile is active and
 * which property source the values came from.
 */
@RestController
@RequestMapping("/api")
public class ConfigController {

    private final DemoProperties properties;
    private final Environment environment;

    public ConfigController(DemoProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    @GetMapping("/config")
    public ConfigView config() {
        return new ConfigView(
                profiles(),
                properties.greeting(),
                properties.retryCount(),
                properties.feature().newUi(),
                properties.feature().bannerText(),
                valueSource("demo.greeting"));
    }

    /**
     * Active profiles, or the resolved default profile when the application runs without
     * one (the {@code local} profile is configured as the default).
     */
    private List<String> profiles() {
        String[] active = environment.getActiveProfiles();
        if (active.length > 0) {
            return List.of(active);
        }
        return List.of(environment.getProperty("spring.profiles.default", "default"));
    }

    /**
     * Returns where the highest-precedence definition of the key comes from, e.g.
     * {@code class path resource [application-local.yml] - 12:15} locally or the Azure
     * App Configuration entry when running in a cloud profile.
     */
    private String valueSource(String key) {
        for (ConfigurationPropertySource source : ConfigurationPropertySources.get(environment)) {
            ConfigurationProperty property =
                    source.getConfigurationProperty(ConfigurationPropertyName.of(key));
            if (property != null) {
                Origin origin = property.getOrigin();
                return origin != null ? origin.toString() : "unknown";
            }
        }
        return "unknown";
    }

    /**
     * Response payload for {@code GET /api/config}.
     *
     * @param activeProfiles      profiles the application runs with
     * @param greeting            {@code demo.greeting}
     * @param retryCount          {@code demo.retry-count}
     * @param newUi               {@code demo.feature.new-ui}
     * @param bannerText          {@code demo.feature.banner-text}
     * @param greetingValueSource property source that supplied {@code demo.greeting}
     */
    public record ConfigView(
            List<String> activeProfiles,
            String greeting,
            int retryCount,
            boolean newUi,
            String bannerText,
            String greetingValueSource) {
    }
}
