package com.ecommerce.inventory.service;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.inventory.dto.ReservationRequest;
import com.ecommerce.inventory.dto.ReservationResponse;
import com.ecommerce.inventory.dto.RestockRequest;
import com.ecommerce.inventory.dto.StockResponse;
import com.ecommerce.inventory.entity.MovementReason;
import com.ecommerce.inventory.entity.Product;
import com.ecommerce.inventory.entity.Stock;
import com.ecommerce.inventory.entity.StockId;
import com.ecommerce.inventory.entity.StockMovement;
import com.ecommerce.inventory.exception.BadRequestException;
import com.ecommerce.inventory.exception.ConflictException;
import com.ecommerce.inventory.exception.NotFoundException;
import com.ecommerce.inventory.mapper.InventoryMapper;
import com.ecommerce.inventory.repository.ProductRepository;
import com.ecommerce.inventory.repository.StockMovementRepository;
import com.ecommerce.inventory.repository.StockRepository;
import com.ecommerce.inventory.repository.WarehouseRepository;

/** Stock levels, restocking and order reservations. Every change is written to stock_movements. */
@Service
public class StockService {

    private static final Logger log = LoggerFactory.getLogger(StockService.class);

    private final StockRepository stockRepository;
    private final StockMovementRepository movementRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;

    public StockService(StockRepository stockRepository, StockMovementRepository movementRepository,
            ProductRepository productRepository, WarehouseRepository warehouseRepository) {
        this.stockRepository = stockRepository;
        this.movementRepository = movementRepository;
        this.productRepository = productRepository;
        this.warehouseRepository = warehouseRepository;
    }

    @Transactional(readOnly = true)
    public StockResponse getStock(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new NotFoundException("Product", productId);
        }
        return InventoryMapper.toResponse(productId, stockRepository.findByIdProductId(productId));
    }

    @Transactional
    public StockResponse restock(RestockRequest request) {
        if (!productRepository.existsById(request.productId())) {
            throw new NotFoundException("Product", request.productId());
        }
        if (!warehouseRepository.existsById(request.warehouseId())) {
            throw new NotFoundException("Warehouse", request.warehouseId());
        }
        Stock stock = stockRepository.findById(new StockId(request.productId(), request.warehouseId()))
                .orElseGet(() -> new Stock(request.productId(), request.warehouseId()));
        stock.add(request.quantity());
        stockRepository.save(stock);
        movementRepository.save(new StockMovement(request.productId(), request.warehouseId(), request.quantity(),
                MovementReason.RESTOCK, null));
        return getStock(request.productId());
    }

    /**
     * Reserves every item or none: if any product is short the whole transaction rolls back.
     * Stock is taken from the warehouses with the most available first.
     */
    @Transactional
    public ReservationResponse reserve(ReservationRequest request) {
        if (movementRepository.existsByOrderIdAndReason(request.orderId(), MovementReason.RESERVE)) {
            throw new ConflictException("Stock is already reserved for order " + request.orderId());
        }
        List<ReservationResponse.Item> reserved = new ArrayList<>();
        for (ReservationRequest.Item item : request.items()) {
            Product product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new NotFoundException("Product", item.productId()));
            if (!product.isActive()) {
                throw new BadRequestException("Product " + item.productId() + " is not available");
            }
            List<Stock> stocks = stockRepository.findForUpdate(item.productId());
            int available = stocks.stream().mapToInt(Stock::getQuantityAvailable).sum();
            if (available < item.quantity()) {
                throw new ConflictException("Insufficient stock for product " + item.productId()
                        + ": requested " + item.quantity() + ", available " + available);
            }
            allocate(request.orderId(), item, stocks);
            reserved.add(new ReservationResponse.Item(product.getId(), item.quantity(), product.getPrice(),
                    product.getCurrency()));
        }
        log.info("Reserved stock for order {}", request.orderId());
        return new ReservationResponse(request.orderId(), reserved);
    }

    /** Returns reserved stock to the warehouses it came from. Safe to call more than once. */
    @Transactional
    public void release(Long orderId) {
        if (movementRepository.existsByOrderIdAndReason(orderId, MovementReason.RELEASE)) {
            return;
        }
        List<StockMovement> reservations = movementRepository.findByOrderIdAndReason(orderId, MovementReason.RESERVE);
        if (reservations.isEmpty()) {
            throw new NotFoundException("Reservation for order", orderId);
        }
        for (StockMovement reservation : reservations) {
            int quantity = -reservation.getChange();
            Stock stock = stockRepository.findById(new StockId(reservation.getProductId(), reservation.getWarehouseId()))
                    .orElseThrow(() -> new IllegalStateException("Stock row missing for reservation " + reservation.getId()));
            stock.release(quantity);
            movementRepository.save(new StockMovement(reservation.getProductId(), reservation.getWarehouseId(),
                    quantity, MovementReason.RELEASE, orderId));
        }
        log.info("Released stock for order {}", orderId);
    }

    private void allocate(Long orderId, ReservationRequest.Item item, List<Stock> stocks) {
        int remaining = item.quantity();
        for (Stock stock : stocks) {
            if (remaining == 0) {
                break;
            }
            int take = Math.min(remaining, stock.getQuantityAvailable());
            if (take == 0) {
                continue;
            }
            stock.reserve(take);
            movementRepository.save(new StockMovement(item.productId(), stock.getId().warehouseId(), -take,
                    MovementReason.RESERVE, orderId));
            remaining -= take;
        }
    }
}
