package com.ecommerce.analytics.dto;

import java.math.BigDecimal;

public record TopProductResponse(Long productId, long quantitySold, BigDecimal revenue) {
}
