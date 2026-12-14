package com.gec.demos.otel.inventory;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class InventoryClient {

    private final RestTemplate restTemplate;
    private final Environment environment;

    public InventoryClient(RestTemplate restTemplate, Environment environment) {
        this.restTemplate = restTemplate;
        this.environment = environment;
    }

    public InventoryResponse lookup(String itemId) {
        // demo.inventory.base-url is an escape hatch; by default we call our own running server,
        // whose real port is published as local.server.port (needed by random-port tests).
        String baseUrl = environment.getProperty("demo.inventory.base-url");
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "http://localhost:" + environment.getProperty("local.server.port", "8080");
        }
        return restTemplate.getForObject(baseUrl + "/api/inventory/{itemId}", InventoryResponse.class, itemId);
    }
}
