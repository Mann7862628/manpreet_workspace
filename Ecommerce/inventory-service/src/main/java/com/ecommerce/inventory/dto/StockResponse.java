package com.ecommerce.inventory.dto;

import java.util.List;

public record StockResponse(Long productId, int totalAvailable, int totalReserved, List<WarehouseStock> warehouses) {

    public record WarehouseStock(Long warehouseId, int available, int reserved, int reorderLevel) {
    }
}
