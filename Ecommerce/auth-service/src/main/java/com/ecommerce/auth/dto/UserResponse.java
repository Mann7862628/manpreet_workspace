package com.ecommerce.auth.dto;

import java.time.Instant;
import java.util.Set;

public record UserResponse(Long id, String email, String fullName, String status, Set<String> roles, Instant createdAt) {
}
