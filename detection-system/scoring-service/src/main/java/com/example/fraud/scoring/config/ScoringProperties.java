package com.example.fraud.scoring.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * All scoring thresholds and weights. Defaults are placeholders to confirm (CLAUDE.md: thresholds
 * and weights live in configuration, never in code).
 */
@Validated
@ConfigurationProperties("fraud.scoring")
public record ScoringProperties(
        @Valid @NotNull Thresholds thresholds,
        @Valid @NotNull Weights weights,
        @Valid @NotNull ModelService modelService,
        @Valid @NotNull Features features) {

    /** finalScore >= decline -> DECLINE; >= review -> REVIEW; otherwise APPROVE. */
    public record Thresholds(
            @DefaultValue("0.50") @DecimalMin("0.0") @DecimalMax("1.0") double review,
            @DefaultValue("0.85") @DecimalMin("0.0") @DecimalMax("1.0") double decline) {
    }

    /** finalScore = rules * ruleScore + model * modelScore (when the model answered). */
    public record Weights(
            @DefaultValue("0.4") @DecimalMin("0.0") @DecimalMax("1.0") double rules,
            @DefaultValue("0.6") @DecimalMin("0.0") @DecimalMax("1.0") double model) {
    }

    /**
     * model-service MCP endpoint ({@code url} + {@code /mcp}). requestTimeout bounds each
     * score_transaction call; initTimeout bounds the MCP initialize handshake (done once, then reused).
     */
    public record ModelService(
            @NotBlank @DefaultValue("http://localhost:8090") String url,
            @NotBlank @DefaultValue("/mcp") String mcpEndpoint,
            @NotNull @DefaultValue("50ms") Duration connectTimeout,
            @NotNull @DefaultValue("100ms") Duration requestTimeout,
            @NotNull @DefaultValue("1s") Duration initTimeout) {
    }

    public record Features(
            @NotNull @DefaultValue("1h") Duration shortWindow,
            @NotNull @DefaultValue("24h") Duration longWindow,
            @NotNull @DefaultValue("90d") Duration deviceMemory) {
    }
}
