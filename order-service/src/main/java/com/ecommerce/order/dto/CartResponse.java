package com.ecommerce.order.dto;

import java.util.List;

public record CartResponse(Long userId, List<Item> items) {

    public record Item(Long productId, int quantity) {
    }
}
