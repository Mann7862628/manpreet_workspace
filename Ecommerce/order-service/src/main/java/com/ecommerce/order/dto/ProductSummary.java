package com.ecommerce.order.dto;

import java.math.BigDecimal;

/** The fields order-service reads from inventory-service's product response. */
public record ProductSummary(Long id, String name, BigDecimal price, String currency, boolean active) {
}
