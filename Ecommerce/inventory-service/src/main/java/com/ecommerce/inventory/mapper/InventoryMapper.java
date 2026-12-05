package com.ecommerce.inventory.mapper;

import java.util.List;

import com.ecommerce.inventory.dto.CategoryResponse;
import com.ecommerce.inventory.dto.ProductResponse;
import com.ecommerce.inventory.dto.StockResponse;
import com.ecommerce.inventory.dto.WarehouseResponse;
import com.ecommerce.inventory.entity.Category;
import com.ecommerce.inventory.entity.Product;
import com.ecommerce.inventory.entity.Stock;
import com.ecommerce.inventory.entity.Warehouse;

public final class InventoryMapper {

    private InventoryMapper() {
    }

    public static CategoryResponse toResponse(Category category) {
        Long parentId = category.getParent() == null ? null : category.getParent().getId();
        return new CategoryResponse(category.getId(), category.getName(), category.getSlug(), parentId);
    }

    public static ProductResponse toResponse(Product product) {
        Long categoryId = product.getCategory() == null ? null : product.getCategory().getId();
        return new ProductResponse(product.getId(), product.getSku(), product.getName(), product.getDescription(),
                product.getPrice(), product.getCurrency(), categoryId, product.isActive());
    }

    public static WarehouseResponse toResponse(Warehouse warehouse) {
        return new WarehouseResponse(warehouse.getId(), warehouse.getCode(), warehouse.getName(),
                warehouse.getCity(), warehouse.getCountry());
    }

    public static StockResponse toResponse(Long productId, List<Stock> stocks) {
        List<StockResponse.WarehouseStock> perWarehouse = stocks.stream()
                .map(s -> new StockResponse.WarehouseStock(s.getId().warehouseId(), s.getQuantityAvailable(),
                        s.getQuantityReserved(), s.getReorderLevel()))
                .toList();
        int available = stocks.stream().mapToInt(Stock::getQuantityAvailable).sum();
        int reserved = stocks.stream().mapToInt(Stock::getQuantityReserved).sum();
        return new StockResponse(productId, available, reserved, perWarehouse);
    }
}
