package com.ecommerce.analytics.document;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** One document per day and currency. {@code id} is "yyyy-MM-dd:CUR". */
@Document("daily_sales")
public record DailySales(@Id String id, @Indexed LocalDate date, long totalOrders, BigDecimal totalRevenue,
        String currency) {

    public static String idFor(LocalDate date, String currency) {
        return date + ":" + currency;
    }
}
