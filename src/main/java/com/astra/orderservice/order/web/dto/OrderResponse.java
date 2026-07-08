package com.astra.orderservice.order.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Full order view returned by the API. */
public record OrderResponse(
        UUID orderId,
        String customerName,
        List<LineItemDto> items,
        String status,
        BigDecimal totalAmount,
        String cancelReason,
        Instant createdAt,
        Instant updatedAt) {
}
