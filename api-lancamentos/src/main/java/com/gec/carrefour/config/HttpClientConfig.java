package com.gec.carrefour.config;

import org.slf4j.Logger;
import org.slf4j.MDC;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

@Configuration
public class HttpClientConfig {

    public final int instanceId;
    private final Logger log;

    /**
     * <p>DI Constructor.</p>
     */
    public HttpClientConfig() {
        this.instanceId = getInstanceId(HttpClientConfig.class);
        this.log = createLogger(HttpClientConfig.class);
        log.info("#{}", instanceId);
    }

    /**
     * The Azure Monitor distro instruments RestTemplate (client span + W3C traceparent header).
     * This interceptor adds the functional correlation id on top of that technical propagation.
     */
    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        final RestTemplate temp;
        log.debug("#{}, creating rest template ...", instanceId);
        temp = builder
                .additionalInterceptors((request, body, execution) -> {
                    String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
                    if (correlationId != null) {
                        request.getHeaders().set(CorrelationIdFilter.HEADER, correlationId);
                    }
                    return execution.execute(request, body);
                })
                .build();
        log.debug("#{}, rest template created.", instanceId);
        return temp;
    }
}
