package com.gec.demos.otel.order;

public record OrderResponse(
        String orderId,
        String status,
        InventoryView inventory,
        String correlationId,
        String traceId,
        String spanId) {

    /** {@code traceId} is the id the simulated inventory service saw for this call. */
    public record InventoryView(int available, String warehouse, String traceId) {
    }
}
