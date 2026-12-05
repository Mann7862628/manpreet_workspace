package com.example.fraud.scoring.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.example.fraud.common.event.Decision;
import com.example.fraud.scoring.TestData;

/** Runs the real Flyway migrations against PostgreSQL. Needs Docker; runs with `mvnw verify`. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class ScoringRepositoryIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17")
            .withStartupTimeout(Duration.ofMinutes(3)); // first start after an image pull can be slow

    @Autowired private TransactionRecordRepository transactions;
    @Autowired private RiskAssessmentRepository assessments;
    @Autowired private RuleRepository rules;

    @Test
    void shouldLoadSeededRules() {
        assertThat(rules.findByEnabledTrueOrderByCodeAsc()).extracting(Rule::getCode)
                .contains("HIGH_VELOCITY_1H", "NEW_DEVICE_HIGH_AMOUNT", "VERY_HIGH_AMOUNT");
    }

    @Test
    void shouldStoreAssessmentWithJsonbReasonsAndFindByExternalId() {
        var txn = TestData.transaction("ext-it-1", "1234.5678");
        transactions.saveAndFlush(TransactionRecord.from(txn, Instant.parse("2026-12-01T10:00:01Z")));
        var assessment = new RiskAssessment(UUID.randomUUID(), txn.transactionId(), "ext-it-1", 0.4, null, 0.4,
                Decision.APPROVE, "rules-only", "rs-1234abcd", true, List.of("FOREIGN_COUNTRY", "MODEL_UNAVAILABLE"),
                7, Instant.parse("2026-12-01T10:00:01Z"));
        assessments.saveAndFlush(assessment);

        var found = assessments.findByExternalId("ext-it-1").orElseThrow();
        assertThat(found.getReasons()).containsExactly("FOREIGN_COUNTRY", "MODEL_UNAVAILABLE");
        assertThat(found.getModelScore()).isNull();
        assertThat(transactions.findById(txn.transactionId()).orElseThrow().getAmount())
                .isEqualByComparingTo("1234.5678");
    }
}
