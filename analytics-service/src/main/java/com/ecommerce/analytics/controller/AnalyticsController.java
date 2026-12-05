package com.ecommerce.analytics.controller;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.analytics.dto.DailySalesResponse;
import com.ecommerce.analytics.dto.OrderPlacedEvent;
import com.ecommerce.analytics.dto.TopProductResponse;
import com.ecommerce.analytics.service.AnalyticsService;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    /** Called by order-service only. Returns 202: the event is recorded, nothing is created to fetch. */
    @PostMapping("/events/order-placed")
    @PreAuthorize("hasRole('SERVICE')")
    public ResponseEntity<Void> orderPlaced(@Valid @RequestBody OrderPlacedEvent event) {
        analyticsService.recordOrderPlaced(event);
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/sales/daily")
    @PreAuthorize("hasRole('ADMIN')")
    public List<DailySalesResponse> dailySales(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.dailySales(from, to);
    }

    @GetMapping("/products/top")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TopProductResponse> topProducts(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return analyticsService.topProducts(from, to, limit);
    }
}
