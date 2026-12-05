package com.ecommerce.audit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SecurityEventRequest(
        @Size(max = 64) String userId,
        @NotBlank @Size(max = 64) String eventType,
        @Size(max = 45) String ipAddress,
        @Size(max = 512) String userAgent) {
}
