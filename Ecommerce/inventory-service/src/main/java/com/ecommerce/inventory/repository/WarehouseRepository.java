package com.ecommerce.inventory.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ecommerce.inventory.entity.Warehouse;

public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {

    boolean existsByCode(String code);
}
