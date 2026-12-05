package com.ecommerce.order.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.services")
public record ServicesProperties(String inventoryUrl, String auditUrl, String analyticsUrl) {
}
