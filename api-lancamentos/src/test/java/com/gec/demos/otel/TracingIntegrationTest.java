package com.gec.demos.otel;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

/**
 * The default profile is {@code local}, which deliberately disables the OpenTelemetry SDK. These
 * tests need the real tracer and the W3C propagator, so they switch the SDK back on. With no
 * connection string the starter keeps the instrumentation and disables the exporter, which is
 * exactly the "traces, no export" behaviour these tests assert.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "otel.sdk.disabled=false")
@ActiveProfiles("local") // WOODY+
class TracingIntegrationTest {

    private static final String HEX_TRACE_ID = "[0-9a-f]{32}";
    private static final String HEX_SPAN_ID = "[0-9a-f]{16}";

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private ObjectMapper objectMapper;

    @LocalServerPort
    private int port;

    @Test
    void orderCallHasTraceIdsAndEchoesCorrelationId() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Correlation-Id", "test-correlation-123");

        ResponseEntity<JsonNode> response = rest.exchange("/api/orders/A-1001", HttpMethod.GET,
                new HttpEntity<>(headers), JsonNode.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getHeaders().getFirst("X-Correlation-Id")).isEqualTo("test-correlation-123");

        JsonNode body = response.getBody();
        assertThat(body.get("correlationId").asText()).isEqualTo("test-correlation-123");
        assertThat(body.get("traceId").asText()).matches(HEX_TRACE_ID);
        assertThat(body.get("spanId").asText()).matches(HEX_SPAN_ID);
    }

    @Test
    void downstreamCallContinuesTheSameTrace() {
        ResponseEntity<JsonNode> response = rest.getForEntity("/api/orders/A-1002", JsonNode.class);

        JsonNode body = response.getBody();
        // InventoryController reports the trace id it observed: same trace, different span.
        assertThat(body.get("inventory").get("traceId").asText()).isEqualTo(body.get("traceId").asText());
    }

    @Test
    void generatedCorrelationIdIsPresentWhenCallerSendsNone() {
        ResponseEntity<JsonNode> response = rest.getForEntity("/api/orders/A-1003", JsonNode.class);

        String correlationId = response.getBody().get("correlationId").asText();
        assertThat(correlationId).isNotBlank();
        assertThat(response.getHeaders().getFirst("X-Correlation-Id")).isEqualTo(correlationId);
    }

    @Test
    void inboundTraceparentIsContinuedAsParentContext() throws Exception {
        String traceId = "4bf92f3577b34da6a3ce929d0e0e4736";
        // Plain JDK client: TestRestTemplate's RestTemplate is instrumented and would replace
        // the traceparent header with its own, hiding what we are trying to verify here.
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/inventory/I-1"))
                .header("traceparent", "00-" + traceId + "-00f067aa0ba902b7-01")
                .GET()
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(objectMapper.readTree(response.body()).get("traceId").asText()).isEqualTo(traceId);
    }
}
