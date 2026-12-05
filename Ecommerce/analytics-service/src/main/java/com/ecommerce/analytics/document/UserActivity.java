package com.ecommerce.analytics.document;

import java.time.Instant;
import java.util.Map;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("user_activity")
@CompoundIndex(name = "user_time_idx", def = "{'userId': 1, 'timestamp': -1}")
public record UserActivity(@Id String id, Long userId, String eventType, Instant timestamp,
        Map<String, Object> metadata) {
}
