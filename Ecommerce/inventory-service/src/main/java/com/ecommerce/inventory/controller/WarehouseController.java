package com.ecommerce.inventory.controller;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.inventory.dto.CreateWarehouseRequest;
import com.ecommerce.inventory.dto.WarehouseResponse;
import com.ecommerce.inventory.service.CatalogService;

@RestController
@RequestMapping("/api/v1/warehouses")
@PreAuthorize("hasRole('ADMIN')")
public class WarehouseController {

    private final CatalogService catalogService;

    public WarehouseController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public List<WarehouseResponse> list() {
        return catalogService.listWarehouses();
    }

    @PostMapping
    public ResponseEntity<WarehouseResponse> create(@Valid @RequestBody CreateWarehouseRequest request) {
        WarehouseResponse warehouse = catalogService.createWarehouse(request);
        return ResponseEntity.created(URI.create("/api/v1/warehouses/" + warehouse.id())).body(warehouse);
    }
}
