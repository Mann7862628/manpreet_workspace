package com.ecommerce.order.mapper;

import java.time.Instant;
import java.util.List;

import com.ecommerce.order.dto.CartResponse;
import com.ecommerce.order.dto.OrderPlacedEvent;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.Cart;
import com.ecommerce.order.entity.Order;

public final class OrderMapper {

    private OrderMapper() {
    }

    public static OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                order.getStatus().name(),
                order.getTotalAmount(),
                order.getCurrency(),
                order.getShippingAddress(),
                order.getCreatedAt(),
                order.getItems().stream()
                        .map(i -> new OrderResponse.Item(i.getProductId(), i.getQuantity(), i.getUnitPrice()))
                        .toList(),
                order.getHistory().stream()
                        .map(h -> new OrderResponse.StatusChange(
                                h.getFromStatus() == null ? null : h.getFromStatus().name(),
                                h.getToStatus().name(), h.getChangedBy(), h.getChangedAt()))
                        .toList());
    }

    public static CartResponse toResponse(Cart cart) {
        return new CartResponse(cart.getUserId(), cart.getItems().stream()
                .map(i -> new CartResponse.Item(i.getProductId(), i.getQuantity()))
                .toList());
    }

    public static CartResponse emptyCart(Long userId) {
        return new CartResponse(userId, List.of());
    }

    public static OrderPlacedEvent toPlacedEvent(Order order, Instant placedAt) {
        return new OrderPlacedEvent(order.getId(), order.getUserId(),
                order.getItems().stream()
                        .map(i -> new OrderPlacedEvent.Item(i.getProductId(), i.getQuantity(), i.getUnitPrice()))
                        .toList(),
                order.getTotalAmount(), order.getCurrency(), placedAt);
    }
}
