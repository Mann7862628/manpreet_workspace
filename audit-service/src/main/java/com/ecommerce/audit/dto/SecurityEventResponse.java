package com.ecommerce.audit.dto;

import java.time.Instant;

public record SecurityEventResponse(String id, String userId, String eventType, String ipAddress, String userAgent,
        Instant timestamp) {
}
