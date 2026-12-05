package com.ecommerce.audit.dto;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuditEventRequest(
        @NotBlank @Size(max = 64) String service,
        @NotBlank @Size(max = 64) String action,
        @NotBlank @Size(max = 64) String entityType,
        @NotBlank @Size(max = 64) String entityId,
        @Size(max = 64) String userId,
        Map<String, Object> details) {
}
