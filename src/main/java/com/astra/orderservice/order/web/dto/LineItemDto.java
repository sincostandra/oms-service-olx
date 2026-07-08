package com.astra.orderservice.order.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** A line item in both request and response payloads. */
public record LineItemDto(
        @NotBlank String productName,
        @Min(1) int quantity,
        @NotNull @DecimalMin("0.0") BigDecimal unitPrice) {
}
