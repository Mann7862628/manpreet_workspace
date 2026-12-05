package com.ecommerce.inventory.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReservationRequest(@NotNull Long orderId, @NotEmpty List<@Valid Item> items) {

    public record Item(@NotNull Long productId, @Positive int quantity) {
    }
}
