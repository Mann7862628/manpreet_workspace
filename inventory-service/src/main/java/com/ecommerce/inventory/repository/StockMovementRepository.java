package com.ecommerce.inventory.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ecommerce.inventory.entity.MovementReason;
import com.ecommerce.inventory.entity.StockMovement;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByOrderIdAndReason(Long orderId, MovementReason reason);

    boolean existsByOrderIdAndReason(Long orderId, MovementReason reason);
}
