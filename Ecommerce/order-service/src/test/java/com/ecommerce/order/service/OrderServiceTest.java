package com.ecommerce.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.ecommerce.order.client.EventPublisher;
import com.ecommerce.order.client.InventoryClient;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.dto.ReservationResponse;
import com.ecommerce.order.entity.Cart;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.exception.BadRequestException;
import com.ecommerce.order.exception.ConflictException;
import com.ecommerce.order.exception.NotFoundException;
import com.ecommerce.order.repository.CartRepository;
import com.ecommerce.order.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock private OrderRepository orderRepository;
    @Mock private CartRepository cartRepository;
    @Mock private InventoryClient inventoryClient;
    @Mock private EventPublisher eventPublisher;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, cartRepository, inventoryClient, eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldPlaceOrderWithReservedPricesAndEmptyTheCart() {
        Cart cart = new Cart(7L);
        cart.addItem(10L, 2, NOW);
        cart.addItem(11L, 1, NOW);
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> withId(inv.getArgument(0), 100L));
        when(inventoryClient.reserve(eq(100L), any())).thenReturn(new ReservationResponse(100L, List.of(
                new ReservationResponse.Item(10L, 2, new BigDecimal("9.50"), "USD"),
                new ReservationResponse.Item(11L, 1, new BigDecimal("20.00"), "USD"))));

        OrderResponse order = orderService.placeOrder(7L, new PlaceOrderRequest("1 Main St"));

        assertThat(order.status()).isEqualTo("CONFIRMED");
        assertThat(order.totalAmount()).isEqualByComparingTo("39.00");
        assertThat(order.history()).extracting(OrderResponse.StatusChange::to).containsExactly("PENDING", "CONFIRMED");
        assertThat(cart.isEmpty()).isTrue();
        verify(eventPublisher).orderPlaced(any());
    }

    @Test
    void shouldRejectOrderWhenCartIsEmpty() {
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(new Cart(7L)));

        assertThatThrownBy(() -> orderService.placeOrder(7L, new PlaceOrderRequest("1 Main St")))
                .isInstanceOf(BadRequestException.class);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldNotClearCartWhenStockIsInsufficient() {
        Cart cart = new Cart(7L);
        cart.addItem(10L, 50, NOW);
        when(cartRepository.findByUserId(7L)).thenReturn(Optional.of(cart));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> withId(inv.getArgument(0), 100L));
        when(inventoryClient.reserve(anyLong(), any())).thenThrow(new ConflictException("Insufficient stock"));

        assertThatThrownBy(() -> orderService.placeOrder(7L, new PlaceOrderRequest("1 Main St")))
                .isInstanceOf(ConflictException.class);
        assertThat(cart.isEmpty()).isFalse();
        verify(eventPublisher, never()).orderPlaced(any());
    }

    @Test
    void shouldCancelConfirmedOrderAndReleaseStock() {
        Order order = withId(new Order(7L, "1 Main St", "7", NOW), 100L);
        order.changeStatus(OrderStatus.CONFIRMED, "system", NOW);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.cancelOrder(100L, 7L, false);

        assertThat(response.status()).isEqualTo("CANCELLED");
        verify(inventoryClient).release(100L);
    }

    @Test
    void shouldRejectCancellingShippedOrder() {
        Order order = withId(new Order(7L, "1 Main St", "7", NOW), 100L);
        order.changeStatus(OrderStatus.SHIPPED, "system", NOW);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancelOrder(100L, 7L, false)).isInstanceOf(ConflictException.class);
        verify(inventoryClient, never()).release(anyLong());
    }

    @Test
    void shouldHideOtherUsersOrdersFromCustomers() {
        when(orderRepository.findById(100L)).thenReturn(Optional.of(withId(new Order(8L, "x", "8", NOW), 100L)));

        assertThatThrownBy(() -> orderService.getOrder(100L, 7L, false)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldLetAdminSeeAnyOrder() {
        when(orderRepository.findById(100L)).thenReturn(Optional.of(withId(new Order(8L, "x", "8", NOW), 100L)));

        assertThat(orderService.getOrder(100L, 1L, true).userId()).isEqualTo(8L);
    }

    private static Order withId(Order order, Long id) {
        ReflectionTestUtils.setField(order, "id", id);
        return order;
    }
}
