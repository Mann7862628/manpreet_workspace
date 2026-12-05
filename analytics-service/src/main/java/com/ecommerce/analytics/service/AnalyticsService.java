package com.ecommerce.analytics.service;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.group;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.limit;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.match;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.newAggregation;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.project;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import com.ecommerce.analytics.document.DailySales;
import com.ecommerce.analytics.document.ProductSales;
import com.ecommerce.analytics.document.UserActivity;
import com.ecommerce.analytics.dto.DailySalesResponse;
import com.ecommerce.analytics.dto.OrderPlacedEvent;
import com.ecommerce.analytics.dto.TopProductResponse;
import com.ecommerce.analytics.exception.BadRequestException;

/**
 * Keeps pre-aggregated sales counters up to date. Counters are updated with atomic upserts ($inc),
 * so concurrent events for the same day are safe.
 */
@Service
public class AnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsService.class);
    private static final int MAX_RANGE_DAYS = 366;

    private final MongoTemplate mongoTemplate;

    public AnalyticsService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public void recordOrderPlaced(OrderPlacedEvent event) {
        LocalDate day = LocalDate.ofInstant(event.placedAt(), ZoneOffset.UTC);

        mongoTemplate.upsert(
                Query.query(Criteria.where("_id").is(DailySales.idFor(day, event.currency()))),
                new Update()
                        .setOnInsert("date", day)
                        .setOnInsert("currency", event.currency())
                        .inc("totalOrders", 1)
                        .inc("totalRevenue", event.totalAmount()),
                DailySales.class);

        for (OrderPlacedEvent.Item item : event.items()) {
            BigDecimal lineRevenue = item.unitPrice().multiply(BigDecimal.valueOf(item.quantity()));
            mongoTemplate.upsert(
                    Query.query(Criteria.where("_id").is(ProductSales.idFor(item.productId(), day))),
                    new Update()
                            .setOnInsert("productId", item.productId())
                            .setOnInsert("date", day)
                            .inc("quantitySold", item.quantity())
                            .inc("revenue", lineRevenue),
                    ProductSales.class);
        }

        mongoTemplate.insert(new UserActivity(null, event.userId(), "ORDER_PLACED", event.placedAt(),
                Map.of("orderId", event.orderId(), "totalAmount", event.totalAmount())));
        log.info("Recorded analytics for order {}", event.orderId());
    }

    public List<DailySalesResponse> dailySales(LocalDate from, LocalDate to) {
        validateRange(from, to);
        Query query = Query.query(Criteria.where("date").gte(from).lte(to)).with(Sort.by("date"));
        return mongoTemplate.find(query, DailySales.class).stream()
                .map(d -> new DailySalesResponse(d.date(), d.currency(), d.totalOrders(), d.totalRevenue()))
                .toList();
    }

    public List<TopProductResponse> topProducts(LocalDate from, LocalDate to, int limit) {
        validateRange(from, to);
        Aggregation aggregation = newAggregation(
                match(Criteria.where("date").gte(from).lte(to)),
                group("productId").sum("quantitySold").as("quantitySold").sum("revenue").as("revenue"),
                sort(Sort.Direction.DESC, "quantitySold"),
                limit(limit),
                project("quantitySold", "revenue").and("productId").previousOperation());
        return mongoTemplate.aggregate(aggregation, ProductSales.class, TopProductResponse.class).getMappedResults();
    }

    private static void validateRange(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BadRequestException("'from' must not be after 'to'");
        }
        if (from.plusDays(MAX_RANGE_DAYS).isBefore(to)) {
            throw new BadRequestException("Date range must not exceed " + MAX_RANGE_DAYS + " days");
        }
    }
}
