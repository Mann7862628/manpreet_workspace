package com.example.fraud.cases.api;

import com.example.fraud.cases.domain.Resolution;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveRequest(@NotNull Resolution resolution, @Size(max = 2000) String notes) {
}
