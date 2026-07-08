package com.astra.orderservice.order.web.dto;

import com.astra.orderservice.order.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

/** Drives the order lifecycle. {@code reason} is required only for some transitions (e.g. cancel). */
public record StatusChangeRequest(
        @NotNull OrderStatus status,
        String reason) {
}
