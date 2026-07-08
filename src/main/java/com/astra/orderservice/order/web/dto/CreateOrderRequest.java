package com.astra.orderservice.order.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * Create payload. Server-owned fields (orderId, status, totalAmount, timestamps)
 * are intentionally absent; supplying them is rejected as an unknown property.
 */
public record CreateOrderRequest(
        @NotBlank String customerName,
        @NotEmpty @Valid List<LineItemDto> items) {
}
