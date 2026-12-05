package com.ecommerce.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.services")
public record ServicesProperties(String auditUrl) {
}
