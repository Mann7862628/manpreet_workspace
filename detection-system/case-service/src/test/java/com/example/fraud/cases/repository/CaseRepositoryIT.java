package com.example.fraud.cases.repository;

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
import org.springframework.data.domain.PageRequest;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.example.fraud.cases.domain.CaseStatus;
import com.example.fraud.cases.domain.Resolution;
import com.example.fraud.common.event.Decision;
import com.example.fraud.common.event.LabelSource;
import com.example.fraud.common.event.LabelValue;

/** Runs the real Flyway migrations against PostgreSQL. Needs Docker; runs with `mvnw verify`. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class CaseRepositoryIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17")
            .withStartupTimeout(Duration.ofMinutes(3)); // first start after an image pull can be slow

    @Autowired private FraudCaseRepository cases;
    @Autowired private LabelRepository labels;

    @Test
    void shouldFilterByStatusAndStoreLabels() {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        var open = new FraudCase(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "acct-1",
                Decision.REVIEW, 0.6, List.of("HIGH_VELOCITY_1H"), now);
        var closed = new FraudCase(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "acct-2",
                Decision.REVIEW, 0.7, List.of("FOREIGN_COUNTRY"), now);
        closed.resolve(Resolution.FRAUD, "confirmed", now);
        cases.saveAndFlush(open);
        cases.saveAndFlush(closed);
        labels.saveAndFlush(new Label(UUID.randomUUID(), closed.getTransactionId(), closed.getId(), LabelValue.FRAUD,
                LabelSource.ANALYST, now));

        var page = cases.findByStatus(CaseStatus.OPEN, PageRequest.of(0, 10));

        assertThat(page.getContent()).singleElement().satisfies(c -> {
            assertThat(c.getId()).isEqualTo(open.getId());
            assertThat(c.getReasons()).containsExactly("HIGH_VELOCITY_1H");
        });
        assertThat(cases.existsByAssessmentId(closed.getAssessmentId())).isTrue();
        assertThat(labels.findByTransactionId(closed.getTransactionId())).singleElement()
                .extracting(Label::getLabel).isEqualTo(LabelValue.FRAUD);
    }
}
