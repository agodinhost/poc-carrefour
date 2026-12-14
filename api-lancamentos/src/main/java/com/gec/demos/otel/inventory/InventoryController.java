package com.gec.demos.otel.inventory;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Simulates a second service, reached over HTTP by {@link InventoryClient}. */
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private static final Logger log = LoggerFactory.getLogger(InventoryController.class);

    @GetMapping("/{itemId}")
    public InventoryResponse getInventory(@PathVariable String itemId) {
        // Server span for this request; its parent is the caller's client span.
        SpanContext spanContext = Span.current().getSpanContext();
        log.info("Inventory lookup for {} in trace {}", itemId, spanContext.getTraceId());
        return new InventoryResponse(itemId, 42, "WH-01", spanContext.getTraceId(), spanContext.getSpanId());
    }
}
