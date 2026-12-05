package com.ecommerce.inventory.dto;

import java.math.BigDecimal;
import java.util.List;

/** Confirms a reservation and returns the current unit price, which order-service copies onto the order. */
public record ReservationResponse(Long orderId, List<Item> items) {

    public record Item(Long productId, int quantity, BigDecimal unitPrice, String currency) {
    }
}
