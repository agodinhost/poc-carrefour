package com.gec.otel.inventory;

public record InventoryResponse(
        String itemId,
        int available,
        String warehouse,
        String traceId,
        String spanId) {
}
