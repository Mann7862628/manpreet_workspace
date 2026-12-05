package com.ecommerce.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Body for analytics-service POST /api/v1/analytics/events/order-placed. */
public record OrderPlacedEvent(Long orderId, Long userId, List<Item> items, BigDecimal totalAmount, String currency,
        Instant placedAt) {

    public record Item(Long productId, int quantity, BigDecimal unitPrice) {
    }
}
