package com.ecommerce.audit.dto;

import java.time.Instant;
import java.util.Map;

public record AuditEventResponse(String id, String service, String action, String entityType, String entityId,
        String userId, Instant timestamp, Map<String, Object> details) {
}
