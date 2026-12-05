package com.ecommerce.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.ecommerce.inventory.dto.ReservationRequest;
import com.ecommerce.inventory.dto.ReservationResponse;
import com.ecommerce.inventory.entity.MovementReason;
import com.ecommerce.inventory.entity.Product;
import com.ecommerce.inventory.entity.Stock;
import com.ecommerce.inventory.entity.StockId;
import com.ecommerce.inventory.entity.StockMovement;
import com.ecommerce.inventory.exception.ConflictException;
import com.ecommerce.inventory.repository.ProductRepository;
import com.ecommerce.inventory.repository.StockMovementRepository;
import com.ecommerce.inventory.repository.StockRepository;
import com.ecommerce.inventory.repository.WarehouseRepository;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock private StockRepository stockRepository;
    @Mock private StockMovementRepository movementRepository;
    @Mock private ProductRepository productRepository;
    @Mock private WarehouseRepository warehouseRepository;
    @InjectMocks private StockService stockService;

    @Test
    void shouldReserveAcrossWarehousesAndReturnCurrentPrice() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product(10L, "19.99")));
        Stock main = stock(10L, 1L, 3);
        Stock second = stock(10L, 2L, 5);
        when(stockRepository.findForUpdate(10L)).thenReturn(List.of(second, main));

        ReservationResponse response = stockService.reserve(
                new ReservationRequest(99L, List.of(new ReservationRequest.Item(10L, 7))));

        assertThat(response.items()).singleElement()
                .satisfies(item -> assertThat(item.unitPrice()).isEqualByComparingTo("19.99"));
        assertThat(second.getQuantityAvailable()).isZero();
        assertThat(main.getQuantityAvailable()).isEqualTo(1);
        assertThat(main.getQuantityReserved() + second.getQuantityReserved()).isEqualTo(7);
        verify(movementRepository, times(2)).save(any(StockMovement.class));
    }

    @Test
    void shouldRejectReservationWhenStockIsInsufficient() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product(10L, "5.00")));
        when(stockRepository.findForUpdate(10L)).thenReturn(List.of(stock(10L, 1L, 2)));

        assertThatThrownBy(() -> stockService.reserve(
                new ReservationRequest(99L, List.of(new ReservationRequest.Item(10L, 3)))))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Insufficient stock");
        verify(movementRepository, never()).save(any());
    }

    @Test
    void shouldRejectSecondReservationForSameOrder() {
        when(movementRepository.existsByOrderIdAndReason(99L, MovementReason.RESERVE)).thenReturn(true);

        assertThatThrownBy(() -> stockService.reserve(
                new ReservationRequest(99L, List.of(new ReservationRequest.Item(10L, 1)))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldReleaseReservedStockToOriginalWarehouse() {
        Stock stock = stock(10L, 1L, 5);
        stock.reserve(2);
        when(movementRepository.findByOrderIdAndReason(99L, MovementReason.RESERVE))
                .thenReturn(List.of(new StockMovement(10L, 1L, -2, MovementReason.RESERVE, 99L)));
        when(stockRepository.findById(new StockId(10L, 1L))).thenReturn(Optional.of(stock));

        stockService.release(99L);

        assertThat(stock.getQuantityAvailable()).isEqualTo(5);
        assertThat(stock.getQuantityReserved()).isZero();
        ArgumentCaptor<StockMovement> movement = ArgumentCaptor.forClass(StockMovement.class);
        verify(movementRepository).save(movement.capture());
        assertThat(movement.getValue().getReason()).isEqualTo(MovementReason.RELEASE);
        assertThat(movement.getValue().getChange()).isEqualTo(2);
    }

    @Test
    void shouldIgnoreReleaseThatAlreadyHappened() {
        when(movementRepository.existsByOrderIdAndReason(99L, MovementReason.RELEASE)).thenReturn(true);

        stockService.release(99L);

        verify(movementRepository, never()).findByOrderIdAndReason(any(), any());
    }

    private static Product product(Long id, String price) {
        Product product = new Product("SKU-" + id, null, "Product " + id, null, new BigDecimal(price), "USD");
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }

    private static Stock stock(Long productId, Long warehouseId, int available) {
        Stock stock = new Stock(productId, warehouseId);
        if (available > 0) {
            stock.add(available);
        }
        return stock;
    }
}
