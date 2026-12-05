package com.example.fraud.scoring.api;

import java.math.BigDecimal;
import java.time.Instant;

import com.example.fraud.common.event.Channel;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** contracts/openapi/scoring-api.v1.yaml#/components/schemas/ScoreRequest */
public record ScoreRequest(
        @NotBlank @Size(max = 100) String externalId,
        @NotBlank @Size(max = 100) String accountId,
        @Size(max = 100) String merchantId,
        @NotNull @DecimalMin("0.0000") @Digits(integer = 15, fraction = 4) BigDecimal amount,
        @NotNull @Pattern(regexp = "^[A-Z]{3}$") String currency,
        @NotNull Channel channel,
        @Size(max = 200) String deviceId,
        @Size(max = 45) String ipAddress,
        @Pattern(regexp = "^[A-Z]{2}$") String country,
        @NotNull Instant occurredAt) {
}
