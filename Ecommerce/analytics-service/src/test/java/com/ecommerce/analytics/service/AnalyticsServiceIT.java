package com.ecommerce.analytics.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

import com.ecommerce.analytics.dto.OrderPlacedEvent;

/** Checks the $inc upserts and the aggregation against a real MongoDB. Needs Docker; runs with `mvn verify`. */
@DataMongoTest(properties = "spring.data.mongodb.representation.big-decimal=decimal128")
@Import(AnalyticsService.class)
@Testcontainers
class AnalyticsServiceIT {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

    @Autowired private AnalyticsService analyticsService;

    @Test
    void shouldAccumulateSalesAndRankProducts() {
        Instant day = Instant.parse("2026-03-15T10:00:00Z");
        analyticsService.recordOrderPlaced(order(1L, day, new OrderPlacedEvent.Item(10L, 2, new BigDecimal("9.50"))));
        analyticsService.recordOrderPlaced(order(2L, day, new OrderPlacedEvent.Item(10L, 1, new BigDecimal("9.50")),
                new OrderPlacedEvent.Item(11L, 5, new BigDecimal("1.00"))));

        LocalDate date = LocalDate.of(2026, 3, 15);
        var daily = analyticsService.dailySales(date, date);
        assertThat(daily).singleElement().satisfies(d -> {
            assertThat(d.totalOrders()).isEqualTo(2);
            assertThat(d.totalRevenue()).isEqualByComparingTo("33.50");
        });

        var top = analyticsService.topProducts(date, date, 10);
        assertThat(top).extracting(t -> t.productId()).containsExactly(11L, 10L);
        assertThat(top.get(1).revenue()).isEqualByComparingTo("28.50");
    }

    private static OrderPlacedEvent order(Long id, Instant at, OrderPlacedEvent.Item... items) {
        BigDecimal total = List.of(items).stream()
                .map(i -> i.unitPrice().multiply(BigDecimal.valueOf(i.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new OrderPlacedEvent(id, 7L, List.of(items), total, "USD", at);
    }
}
