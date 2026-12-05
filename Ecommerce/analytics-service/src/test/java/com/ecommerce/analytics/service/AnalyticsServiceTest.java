package com.ecommerce.analytics.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import com.ecommerce.analytics.document.DailySales;
import com.ecommerce.analytics.document.ProductSales;
import com.ecommerce.analytics.document.UserActivity;
import com.ecommerce.analytics.dto.OrderPlacedEvent;
import com.ecommerce.analytics.exception.BadRequestException;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock private MongoTemplate mongoTemplate;
    @InjectMocks private AnalyticsService analyticsService;

    @Test
    void shouldIncrementDailyAndPerProductCounters() {
        OrderPlacedEvent event = new OrderPlacedEvent(100L, 7L, List.of(
                new OrderPlacedEvent.Item(10L, 2, new BigDecimal("9.50")),
                new OrderPlacedEvent.Item(11L, 1, new BigDecimal("20.00"))),
                new BigDecimal("39.00"), "USD", Instant.parse("2026-03-15T23:30:00Z"));

        analyticsService.recordOrderPlaced(event);

        ArgumentCaptor<Query> dailyQuery = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> dailyUpdate = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).upsert(dailyQuery.capture(), dailyUpdate.capture(), eq(DailySales.class));
        assertThat(dailyQuery.getValue().getQueryObject().get("_id")).isEqualTo("2026-03-15:USD");
        Document inc = (Document) dailyUpdate.getValue().getUpdateObject().get("$inc");
        assertThat(inc.get("totalOrders")).isEqualTo(1);
        assertThat(inc.get("totalRevenue")).isEqualTo(new BigDecimal("39.00"));

        ArgumentCaptor<Update> productUpdates = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, times(2)).upsert(any(Query.class), productUpdates.capture(), eq(ProductSales.class));
        Document firstInc = (Document) productUpdates.getAllValues().getFirst().getUpdateObject().get("$inc");
        assertThat(firstInc.get("revenue")).isEqualTo(new BigDecimal("19.00"));
        verify(mongoTemplate).insert(any(UserActivity.class));
    }

    @Test
    void shouldRejectReversedDateRange() {
        assertThatThrownBy(() -> analyticsService.dailySales(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void shouldRejectRangeLongerThanAYear() {
        assertThatThrownBy(() -> analyticsService.topProducts(LocalDate.of(2024, 1, 1), LocalDate.of(2026, 1, 1), 10))
                .isInstanceOf(BadRequestException.class);
    }
}
