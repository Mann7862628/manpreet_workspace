package com.ecommerce.order.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderStatus;

/** Runs the real Flyway migrations against MySQL. Needs Docker; runs with `mvn verify`. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class OrderRepositoryIT {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired private OrderRepository repository;

    @Test
    void shouldPersistOrderWithItemsAndHistory() {
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        Order order = new Order(7L, "1 Main St", "7", now);
        order.addItem(10L, 2, new BigDecimal("9.50"), "USD");
        order.changeStatus(OrderStatus.CONFIRMED, "system", now);
        repository.saveAndFlush(order);

        var page = repository.findByUserId(7L, PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(1);
        Order saved = page.getContent().getFirst();
        assertThat(saved.getTotalAmount()).isEqualByComparingTo("19.00");
        assertThat(saved.getItems()).hasSize(1);
        assertThat(saved.getHistory()).hasSize(2);
    }
}
