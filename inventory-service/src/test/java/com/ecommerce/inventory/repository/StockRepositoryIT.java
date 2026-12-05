package com.ecommerce.inventory.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import com.ecommerce.inventory.entity.Product;
import com.ecommerce.inventory.entity.Stock;
import com.ecommerce.inventory.entity.Warehouse;

/** Runs the real Flyway migrations against MySQL. Needs Docker; runs with `mvn verify`. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class StockRepositoryIT {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired private ProductRepository productRepository;
    @Autowired private WarehouseRepository warehouseRepository;
    @Autowired private StockRepository stockRepository;

    @Test
    void shouldLockAndReturnStockOrderedByMostAvailable() {
        Product product = productRepository.save(new Product("SKU-1", null, "Mug", null, new BigDecimal("9.50"), "USD"));
        Warehouse east = warehouseRepository.save(new Warehouse("EAST", "East", null, null));
        Warehouse west = warehouseRepository.save(new Warehouse("WEST", "West", null, null));
        Stock small = new Stock(product.getId(), east.getId());
        small.add(2);
        Stock large = new Stock(product.getId(), west.getId());
        large.add(8);
        stockRepository.save(small);
        stockRepository.save(large);

        assertThat(stockRepository.findForUpdate(product.getId()))
                .extracting(Stock::getQuantityAvailable)
                .containsExactly(8, 2);
    }
}
