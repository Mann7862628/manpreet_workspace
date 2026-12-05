package com.ecommerce.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RestockRequest(@NotNull Long productId, @NotNull Long warehouseId, @Positive int quantity) {
}
