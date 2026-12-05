package com.ecommerce.analytics.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailySalesResponse(LocalDate date, String currency, long totalOrders, BigDecimal totalRevenue) {
}
