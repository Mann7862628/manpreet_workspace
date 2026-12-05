package com.ecommerce.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/** Ledger of stock changes. {@code change} is the effect on quantity_available (negative for reservations). */
@Entity
@Table(name = "stock_movements")
public class StockMovement extends BaseEntity {

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "warehouse_id", nullable = false)
    private Long warehouseId;

    @Column(name = "`change`", nullable = false)
    private int change;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MovementReason reason;

    @Column(name = "order_id")
    private Long orderId;

    protected StockMovement() {
    }

    public StockMovement(Long productId, Long warehouseId, int change, MovementReason reason, Long orderId) {
        this.productId = productId;
        this.warehouseId = warehouseId;
        this.change = change;
        this.reason = reason;
        this.orderId = orderId;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getWarehouseId() {
        return warehouseId;
    }

    public int getChange() {
        return change;
    }

    public MovementReason getReason() {
        return reason;
    }

    public Long getOrderId() {
        return orderId;
    }
}
