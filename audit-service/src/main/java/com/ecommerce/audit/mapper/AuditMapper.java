package com.ecommerce.audit.mapper;

import com.ecommerce.audit.document.AuditEvent;
import com.ecommerce.audit.document.SecurityEvent;
import com.ecommerce.audit.dto.AuditEventResponse;
import com.ecommerce.audit.dto.SecurityEventResponse;

public final class AuditMapper {

    private AuditMapper() {
    }

    public static AuditEventResponse toResponse(AuditEvent e) {
        return new AuditEventResponse(e.id(), e.service(), e.action(), e.entityType(), e.entityId(), e.userId(),
                e.timestamp(), e.details());
    }

    public static SecurityEventResponse toResponse(SecurityEvent e) {
        return new SecurityEventResponse(e.id(), e.userId(), e.eventType(), e.ipAddress(), e.userAgent(), e.timestamp());
    }
}
