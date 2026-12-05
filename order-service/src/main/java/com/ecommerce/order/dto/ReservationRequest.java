package com.ecommerce.order.dto;

import java.util.List;

/** Body for inventory-service POST /api/v1/stock/reservations. */
public record ReservationRequest(Long orderId, List<Item> items) {

    public record Item(Long productId, int quantity) {
    }
}
