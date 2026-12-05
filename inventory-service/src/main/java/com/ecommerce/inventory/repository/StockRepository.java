package com.ecommerce.inventory.repository;

import java.util.List;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.ecommerce.inventory.entity.Stock;
import com.ecommerce.inventory.entity.StockId;

public interface StockRepository extends JpaRepository<Stock, StockId> {

    List<Stock> findByIdProductId(Long productId);

    /** Row-locks the product's stock so concurrent reservations can't oversell. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.id.productId = :productId order by s.quantityAvailable desc")
    List<Stock> findForUpdate(Long productId);
}
