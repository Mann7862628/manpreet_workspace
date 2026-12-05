package com.ecommerce.order.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.order.client.EventPublisher;
import com.ecommerce.order.client.InventoryClient;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.dto.ReservationRequest;
import com.ecommerce.order.dto.ReservationResponse;
import com.ecommerce.order.entity.Cart;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.exception.BadRequestException;
import com.ecommerce.order.exception.ConflictException;
import com.ecommerce.order.exception.NotFoundException;
import com.ecommerce.order.mapper.OrderMapper;
import com.ecommerce.order.repository.CartRepository;
import com.ecommerce.order.repository.OrderRepository;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final String SYSTEM = "system";

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final InventoryClient inventoryClient;
    private final EventPublisher eventPublisher;
    private final Clock clock;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository,
            InventoryClient inventoryClient, EventPublisher eventPublisher, Clock clock) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.inventoryClient = inventoryClient;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    /**
     * Turns the user's cart into an order: saves it as PENDING, reserves stock (which also returns the
     * current prices), then confirms it and empties the cart. If the reservation fails nothing is saved.
     */
    @Transactional
    public OrderResponse placeOrder(Long userId, PlaceOrderRequest request) {
        Cart cart = cartRepository.findByUserId(userId)
                .filter(c -> !c.isEmpty())
                .orElseThrow(() -> new BadRequestException("Cart is empty"));
        Instant now = clock.instant();
        Order order = orderRepository.save(new Order(userId, request.shippingAddress(), String.valueOf(userId), now));

        List<ReservationRequest.Item> wanted = cart.getItems().stream()
                .map(i -> new ReservationRequest.Item(i.getProductId(), i.getQuantity()))
                .toList();
        ReservationResponse reservation = inventoryClient.reserve(order.getId(), wanted);
        reservation.items().forEach(i -> order.addItem(i.productId(), i.quantity(), i.unitPrice(), i.currency()));
        order.changeStatus(OrderStatus.CONFIRMED, SYSTEM, now);
        cart.clear();
        Order saved = orderRepository.save(order);

        log.info("Order {} placed by user {}", saved.getId(), userId);
        eventPublisher.audit("ORDER_PLACED", saved.getId(), String.valueOf(userId),
                Map.of("totalAmount", saved.getTotalAmount(), "currency", saved.getCurrency()));
        eventPublisher.orderPlaced(OrderMapper.toPlacedEvent(saved, now));
        return OrderMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId, Long userId, boolean isAdmin) {
        return OrderMapper.toResponse(findVisibleOrder(orderId, userId, isAdmin));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> listOrders(Long userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable).map(OrderMapper::toResponse);
    }

    /** Only PENDING or CONFIRMED orders can be cancelled. Reserved stock is returned to inventory. */
    @Transactional
    public OrderResponse cancelOrder(Long orderId, Long userId, boolean isAdmin) {
        Order order = findVisibleOrder(orderId, userId, isAdmin);
        if (!order.getStatus().isCancellable()) {
            throw new ConflictException("Order " + orderId + " is " + order.getStatus() + " and can no longer be cancelled");
        }
        inventoryClient.release(orderId);
        order.changeStatus(OrderStatus.CANCELLED, String.valueOf(userId), clock.instant());
        log.info("Order {} cancelled by {}", orderId, userId);
        eventPublisher.audit("ORDER_CANCELLED", orderId, String.valueOf(userId), Map.of());
        return OrderMapper.toResponse(order);
    }

    /** Customers only see their own orders; someone else's order is reported as not found. */
    private Order findVisibleOrder(Long orderId, Long userId, boolean isAdmin) {
        return orderRepository.findById(orderId)
                .filter(o -> isAdmin || o.isOwnedBy(userId))
                .orElseThrow(() -> new NotFoundException("Order", orderId));
    }
}
