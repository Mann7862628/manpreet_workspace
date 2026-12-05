package com.ecommerce.auth.dto;

/** Body sent to audit-service. Null fields are allowed. */
public record SecurityEventRequest(String userId, String eventType, String ipAddress, String userAgent) {
}
