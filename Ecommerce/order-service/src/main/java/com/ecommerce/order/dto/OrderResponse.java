package com.ecommerce.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long id, Long userId, String status, BigDecimal totalAmount, String currency,
        String shippingAddress, Instant createdAt, List<Item> items, List<StatusChange> history) {

    public record Item(Long productId, int quantity, BigDecimal unitPrice) {
    }

    public record StatusChange(String from, String to, String changedBy, Instant changedAt) {
    }
}
