package com.ecommerce.audit.document;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** Logins, logouts and other account events from auth-service. Append-only. */
@Document("security_events")
@CompoundIndex(name = "user_time_idx", def = "{'userId': 1, 'timestamp': -1}")
public record SecurityEvent(
        @Id String id,
        String userId,
        String eventType,
        String ipAddress,
        String userAgent,
        Instant timestamp) {
}
