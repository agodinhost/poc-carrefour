package com.gec.demos.otel.order;

import com.gec.demos.otel.inventory.InventoryClient;
import com.gec.demos.otel.inventory.InventoryResponse;
import com.gec.carrefour.config.CorrelationIdFilter;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final Tracer tracer;
    private final InventoryClient inventoryClient;

    public OrderService(OpenTelemetry openTelemetry, InventoryClient inventoryClient) {
        this.tracer = openTelemetry.getTracer("com.example.oteldemo");
        this.inventoryClient = inventoryClient;
    }

    public OrderResponse process(String orderId) {
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);

        // Explicit business span on top of the auto-instrumented HTTP server span.
        Span span = tracer.spanBuilder("order.process")
                .setAttribute("app.order_id", orderId)
                .setAttribute("app.correlation_id", correlationId == null ? "" : correlationId)
                .startSpan();
        try (Scope ignored = span.makeCurrent()) {
            log.info("Processing order {}", orderId);

            InventoryResponse inventory = inventoryClient.lookup(orderId);
            span.setAttribute("app.inventory.warehouse", inventory.warehouse());
            span.setAttribute("app.inventory.available", inventory.available());

            log.info("Order {} confirmed with {} units from {}", orderId, inventory.available(),
                    inventory.warehouse());

            SpanContext spanContext = span.getSpanContext();
            return new OrderResponse(orderId, "CONFIRMED",
                    new OrderResponse.InventoryView(inventory.available(), inventory.warehouse(),
                            inventory.traceId()),
                    correlationId, spanContext.getTraceId(), spanContext.getSpanId());
        } catch (RuntimeException e) {
            span.recordException(e);
            span.setStatus(StatusCode.ERROR, e.getMessage());
            throw e;
        } finally {
            span.end();
        }
    }
}
