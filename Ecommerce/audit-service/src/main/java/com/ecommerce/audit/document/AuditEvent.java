package com.ecommerce.audit.document;

import java.time.Instant;
import java.util.Map;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** A business action recorded by another service. Append-only: never updated or deleted. */
@Document("audit_events")
@CompoundIndex(name = "entity_idx", def = "{'entityType': 1, 'entityId': 1}")
public record AuditEvent(
        @Id String id,
        String service,
        String action,
        String entityType,
        String entityId,
        String userId,
        @Indexed Instant timestamp,
        Map<String, Object> details) {
}
