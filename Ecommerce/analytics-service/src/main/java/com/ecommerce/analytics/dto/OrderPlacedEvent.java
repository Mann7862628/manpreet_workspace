package com.ecommerce.analytics.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/** Sent by order-service after an order is confirmed. */
public record OrderPlacedEvent(
        @NotNull Long orderId,
        @NotNull Long userId,
        @NotEmpty List<@Valid Item> items,
        @NotNull @PositiveOrZero BigDecimal totalAmount,
        @NotBlank String currency,
        @NotNull Instant placedAt) {

    public record Item(@NotNull Long productId, @Positive int quantity, @NotNull @PositiveOrZero BigDecimal unitPrice) {
    }
}
