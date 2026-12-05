package com.ecommerce.inventory.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.inventory.dto.ReservationRequest;
import com.ecommerce.inventory.dto.ReservationResponse;
import com.ecommerce.inventory.dto.RestockRequest;
import com.ecommerce.inventory.dto.StockResponse;
import com.ecommerce.inventory.service.StockService;

@RestController
@RequestMapping("/api/v1/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping("/{productId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public StockResponse get(@PathVariable Long productId) {
        return stockService.getStock(productId);
    }

    @PostMapping("/restock")
    @PreAuthorize("hasRole('ADMIN')")
    public StockResponse restock(@Valid @RequestBody RestockRequest request) {
        return stockService.restock(request);
    }

    /** Called by order-service only. */
    @PostMapping("/reservations")
    @PreAuthorize("hasRole('SERVICE')")
    public ReservationResponse reserve(@Valid @RequestBody ReservationRequest request) {
        return stockService.reserve(request);
    }

    /** Called by order-service only. */
    @PostMapping("/reservations/{orderId}/release")
    @PreAuthorize("hasRole('SERVICE')")
    public ResponseEntity<Void> release(@PathVariable Long orderId) {
        stockService.release(orderId);
        return ResponseEntity.noContent().build();
    }
}
