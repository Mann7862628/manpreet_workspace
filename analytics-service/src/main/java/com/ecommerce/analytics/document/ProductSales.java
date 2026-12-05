package com.ecommerce.analytics.document;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** One document per product per day. {@code id} is "productId:yyyy-MM-dd". */
@Document("product_sales")
@CompoundIndex(name = "product_date_idx", def = "{'productId': 1, 'date': 1}")
public record ProductSales(@Id String id, Long productId, LocalDate date, long quantitySold, BigDecimal revenue) {

    public static String idFor(Long productId, LocalDate date) {
        return productId + ":" + date;
    }
}
