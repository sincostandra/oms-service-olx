package com.astra.orderservice.order.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * Edit payload for an order's editable fields. Does not carry status; lifecycle
 * changes go through the dedicated status endpoint.
 */
public record UpdateOrderRequest(
        @NotBlank String customerName,
        @NotEmpty @Valid List<LineItemDto> items) {
}
