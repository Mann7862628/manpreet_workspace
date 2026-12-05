package com.ecommerce.order.dto;

import java.util.Map;

/** Body for audit-service POST /api/v1/audit-events. */
public record AuditEventRequest(String service, String action, String entityType, String entityId, String userId,
        Map<String, Object> details) {
}
