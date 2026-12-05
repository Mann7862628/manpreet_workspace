package com.ecommerce.order.dto;

import java.math.BigDecimal;
import java.util.List;

public record ReservationResponse(Long orderId, List<Item> items) {

    public record Item(Long productId, int quantity, BigDecimal unitPrice, String currency) {
    }
}
