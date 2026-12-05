package com.example.fraud.cases.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.example.fraud.cases.config.CaseProperties;
import com.example.fraud.cases.domain.CaseStatus;
import com.example.fraud.cases.domain.Resolution;
import com.example.fraud.cases.messaging.LabelPublisher;
import com.example.fraud.cases.repository.FraudCase;
import com.example.fraud.cases.repository.FraudCaseRepository;
import com.example.fraud.cases.repository.Label;
import com.example.fraud.cases.repository.LabelRepository;
import com.example.fraud.common.event.Decision;
import com.example.fraud.common.event.LabelSource;
import com.example.fraud.common.event.LabelValue;
import com.example.fraud.common.event.RiskDecisionEvent;

class CaseServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    private final FraudCaseRepository cases = mock(FraudCaseRepository.class);
    private final LabelRepository labels = mock(LabelRepository.class);
    private final LabelPublisher publisher = mock(LabelPublisher.class);
    private CaseService service;

    @BeforeEach
    void setUp() {
        service = new CaseService(cases, labels, publisher, new CaseProperties(Set.of(Decision.REVIEW)),
                Clock.fixed(NOW, ZoneOffset.UTC));
        when(cases.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(labels.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static RiskDecisionEvent event(Decision decision) {
        return new RiskDecisionEvent(1, UUID.randomUUID(), UUID.randomUUID(), "ext-1", "acct-1",
                new BigDecimal("250.00"), "USD", 0.4, 0.7, 0.58, decision, List.of("HIGH_VELOCITY_1H"), "m:1",
                "rs-1", false, NOW);
    }

    private static FraudCase openCase() {
        return new FraudCase(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "acct-1", Decision.REVIEW,
                0.6, List.of("X"), NOW.minusSeconds(60));
    }

    @Test
    void shouldOpenCaseForReviewDecision() {
        var opened = service.openIfNeeded(event(Decision.REVIEW));

        assertThat(opened).hasValueSatisfying(c -> {
            assertThat(c.getStatus()).isEqualTo(CaseStatus.OPEN);
            assertThat(c.getReasons()).containsExactly("HIGH_VELOCITY_1H");
        });
    }

    @Test
    void shouldIgnoreDecisionsNotConfiguredForReview() {
        assertThat(service.openIfNeeded(event(Decision.APPROVE))).isEmpty();
        assertThat(service.openIfNeeded(event(Decision.DECLINE))).isEmpty();
        verify(cases, never()).save(any());
    }

    @Test
    void shouldNotOpenDuplicateCaseForRedeliveredEvent() {
        var e = event(Decision.REVIEW);
        when(cases.existsByAssessmentId(e.assessmentId())).thenReturn(true);

        assertThat(service.openIfNeeded(e)).isEmpty();
        verify(cases, never()).save(any());
    }

    @Test
    void shouldAssignCaseAndMoveToInReview() {
        var c = openCase();
        when(cases.findById(c.getId())).thenReturn(Optional.of(c));

        service.assign(c.getId(), "analyst-7");

        assertThat(c.getStatus()).isEqualTo(CaseStatus.IN_REVIEW);
        assertThat(c.getAssignee()).isEqualTo("analyst-7");
        assertThat(c.getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldRecordAndPublishAnalystLabelWhenResolvedAsFraud() {
        var c = openCase();
        when(cases.findById(c.getId())).thenReturn(Optional.of(c));

        service.resolve(c.getId(), Resolution.FRAUD, "confirmed with customer");

        assertThat(c.getStatus()).isEqualTo(CaseStatus.CLOSED);
        ArgumentCaptor<Label> captor = ArgumentCaptor.forClass(Label.class);
        verify(publisher).publish(captor.capture());
        assertThat(captor.getValue().getLabel()).isEqualTo(LabelValue.FRAUD);
        assertThat(captor.getValue().getSource()).isEqualTo(LabelSource.ANALYST);
        assertThat(captor.getValue().getCaseId()).isEqualTo(c.getId());
        assertThat(captor.getValue().getTransactionId()).isEqualTo(c.getTransactionId());
    }

    @Test
    void shouldNotCreateLabelForUnknownResolution() {
        var c = openCase();
        when(cases.findById(c.getId())).thenReturn(Optional.of(c));

        service.resolve(c.getId(), Resolution.UNKNOWN, null);

        verify(labels, never()).save(any());
        verify(publisher, never()).publish(any());
    }

    @Test
    void shouldRejectChangesToClosedCase() {
        var c = openCase();
        c.resolve(Resolution.LEGIT, null, NOW);
        when(cases.findById(c.getId())).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.assign(c.getId(), "a")).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.resolve(c.getId(), Resolution.FRAUD, null))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldThrowNotFoundForUnknownCase() {
        UUID id = UUID.randomUUID();
        when(cases.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(id)).isInstanceOf(NotFoundException.class);
    }
}
