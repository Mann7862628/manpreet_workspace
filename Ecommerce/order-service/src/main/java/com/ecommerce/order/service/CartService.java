package com.ecommerce.order.service;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.order.client.InventoryClient;
import com.ecommerce.order.dto.AddCartItemRequest;
import com.ecommerce.order.dto.CartResponse;
import com.ecommerce.order.dto.ProductSummary;
import com.ecommerce.order.entity.Cart;
import com.ecommerce.order.exception.BadRequestException;
import com.ecommerce.order.mapper.OrderMapper;
import com.ecommerce.order.repository.CartRepository;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final InventoryClient inventoryClient;
    private final Clock clock;

    public CartService(CartRepository cartRepository, InventoryClient inventoryClient, Clock clock) {
        this.cartRepository = cartRepository;
        this.inventoryClient = inventoryClient;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        return cartRepository.findByUserId(userId)
                .map(OrderMapper::toResponse)
                .orElseGet(() -> OrderMapper.emptyCart(userId));
    }

    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        ProductSummary product = inventoryClient.getProduct(request.productId());
        if (!product.active()) {
            throw new BadRequestException("Product " + request.productId() + " is not available");
        }
        Cart cart = cartRepository.findByUserId(userId).orElseGet(() -> new Cart(userId));
        cart.addItem(request.productId(), request.quantity(), clock.instant());
        return OrderMapper.toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse removeItem(Long userId, Long productId) {
        return cartRepository.findByUserId(userId)
                .map(cart -> {
                    cart.removeItem(productId);
                    return OrderMapper.toResponse(cart);
                })
                .orElseGet(() -> OrderMapper.emptyCart(userId));
    }
}
