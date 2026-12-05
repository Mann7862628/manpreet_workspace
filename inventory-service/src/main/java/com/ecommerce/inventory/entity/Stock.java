package com.ecommerce.inventory.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Stock level of one product in one warehouse. */
@Entity
@Table(name = "stock")
public class Stock {

    @EmbeddedId
    private StockId id;

    @Column(name = "quantity_available", nullable = false)
    private int quantityAvailable;

    @Column(name = "quantity_reserved", nullable = false)
    private int quantityReserved;

    @Column(name = "reorder_level", nullable = false)
    private int reorderLevel;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Stock() {
    }

    public Stock(Long productId, Long warehouseId) {
        this.id = new StockId(productId, warehouseId);
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void add(int quantity) {
        requirePositive(quantity);
        quantityAvailable += quantity;
    }

    public void reserve(int quantity) {
        requirePositive(quantity);
        if (quantity > quantityAvailable) {
            throw new IllegalStateException("Cannot reserve more than available");
        }
        quantityAvailable -= quantity;
        quantityReserved += quantity;
    }

    public void release(int quantity) {
        requirePositive(quantity);
        int released = Math.min(quantity, quantityReserved);
        quantityReserved -= released;
        quantityAvailable += released;
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
    }

    public StockId getId() {
        return id;
    }

    public int getQuantityAvailable() {
        return quantityAvailable;
    }

    public int getQuantityReserved() {
        return quantityReserved;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }
}
