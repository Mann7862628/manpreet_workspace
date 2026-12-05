package com.ecommerce.inventory.entity;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record StockId(
        @Column(name = "product_id") Long productId,
        @Column(name = "warehouse_id") Long warehouseId) implements Serializable {
}
