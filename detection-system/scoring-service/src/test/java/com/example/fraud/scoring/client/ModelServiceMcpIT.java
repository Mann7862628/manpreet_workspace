package com.example.fraud.scoring.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import com.example.fraud.scoring.TestData;
import com.example.fraud.scoring.config.AppConfigAccess;
import com.example.fraud.scoring.config.ScoringProperties;

/**
 * Cross-language check against a running model-service (real MCP over streamable HTTP).
 * Skipped unless MODEL_SERVICE_URL is set, e.g. after starting model-service with a trained model:
 * {@code MODEL_SERVICE_URL=http://localhost:8090 ./mvnw -pl scoring-service verify -Dit.test=ModelServiceMcpIT}
 */
@EnabledIfEnvironmentVariable(named = "MODEL_SERVICE_URL", matches = "https?://.+")
class ModelServiceMcpIT {

    @Test
    void shouldScoreThroughRealModelServiceOverMcp() {
        var base = TestData.properties();
        var props = new ScoringProperties(base.thresholds(), base.weights(),
                new ScoringProperties.ModelService(System.getenv("MODEL_SERVICE_URL"), "/mcp",
                        Duration.ofSeconds(1), Duration.ofSeconds(2), Duration.ofSeconds(5)),
                base.features());
        var factory = new AppConfigAccess().factory(props);
        var client = new ModelClient(factory);
        try {
            var risky = client.score(UUID.randomUUID(), TestData.features("4500.00", 8, true));
            var safe = client.score(UUID.randomUUID(), TestData.features("12.00", 0, false));

            assertThat(risky).isPresent();
            assertThat(safe).isPresent();
            assertThat(risky.get().version()).isNotBlank();
            assertThat(risky.get().score()).isGreaterThan(safe.get().score());
        } finally {
            client.destroy();
        }
    }
}
