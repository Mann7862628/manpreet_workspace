package com.example.fraud.scoring.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.fraud.common.event.Decision;
import com.example.fraud.scoring.TestData;
import com.example.fraud.scoring.client.ModelClient;
import com.example.fraud.scoring.domain.DecisionPolicy;
import com.example.fraud.scoring.domain.ReasonCodes;
import com.example.fraud.scoring.domain.RuleEngine;
import com.example.fraud.scoring.features.FeatureService;
import com.example.fraud.scoring.messaging.DecisionPublisher;
import com.example.fraud.scoring.repository.RiskAssessment;
import com.example.fraud.scoring.repository.RiskAssessmentRepository;
import com.example.fraud.scoring.repository.RuleRepository;
import com.example.fraud.scoring.repository.TransactionRecordRepository;

class ScoringServiceTest {

    private final FeatureService featureService = mock(FeatureService.class);
    private final RuleRepository ruleRepository = mock(RuleRepository.class);
    private final ModelClient modelClient = mock(ModelClient.class);
    private final TransactionRecordRepository transactions = mock(TransactionRecordRepository.class);
    private final RiskAssessmentRepository assessments = mock(RiskAssessmentRepository.class);
    private final DecisionPublisher publisher = mock(DecisionPublisher.class);
    private final TransactionTemplate tx = mock(TransactionTemplate.class);
    private ScoringService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        when(tx.execute(any())).thenAnswer(inv -> ((TransactionCallback<Object>) inv.getArgument(0))
                .doInTransaction(new SimpleTransactionStatus()));
        org.mockito.Mockito.doAnswer(inv -> {
            ((java.util.function.Consumer<org.springframework.transaction.TransactionStatus>) inv.getArgument(0))
                    .accept(new SimpleTransactionStatus());
            return null;
        }).when(tx).executeWithoutResult(any());
        service = new ScoringService(featureService, ruleRepository, new RuleEngine(), modelClient,
                new DecisionPolicy(TestData.properties()), transactions, assessments, publisher, tx,
                Clock.fixed(Instant.parse("2026-12-01T10:00:01Z"), ZoneOffset.UTC));
        when(ruleRepository.findByEnabledTrueOrderByCodeAsc()).thenReturn(List.of());
        when(featureService.computeAndRecord(any())).thenReturn(TestData.features("25.00", 0, false));
        when(assessments.findByExternalId(any())).thenReturn(Optional.empty());
    }

    @Test
    void shouldUseModelScoreAndPublishDecision() {
        when(modelClient.score(any(), any())).thenReturn(Optional.of(new ModelClient.ModelScore(0.1, "fraud-model:3")));
        var txn = TestData.transaction("ext-1", "25.00");

        RiskAssessment a = service.score(txn);

        assertThat(a.getDecision()).isEqualTo(Decision.APPROVE);
        assertThat(a.getModelVersion()).isEqualTo("fraud-model:3");
        assertThat(a.getModelScore()).isEqualTo(0.1);
        assertThat(a.isModelFallback()).isFalse();
        assertThat(a.getRulesetVersion()).startsWith("rs-");
        verify(transactions).save(any());
        verify(assessments).save(a);
        verify(publisher).publish(eq(a), eq(txn));
    }

    @Test
    void shouldFallBackToRulesOnlyWhenModelUnavailable() {
        when(modelClient.score(any(), any())).thenReturn(Optional.empty());

        RiskAssessment a = service.score(TestData.transaction("ext-2", "25.00"));

        assertThat(a.isModelFallback()).isTrue();
        assertThat(a.getModelScore()).isNull();
        assertThat(a.getModelVersion()).isEqualTo(ScoringService.RULES_ONLY_MODEL_VERSION);
        assertThat(a.getReasons()).contains(ReasonCodes.MODEL_UNAVAILABLE);
        verify(publisher).publish(eq(a), any());
    }

    @Test
    void shouldReturnExistingAssessmentForSameExternalIdWithoutRescoring() {
        RiskAssessment existing = mock(RiskAssessment.class);
        when(assessments.findByExternalId("ext-3")).thenReturn(Optional.of(existing));

        assertThat(service.score(TestData.transaction("ext-3", "25.00"))).isSameAs(existing);
        verifyNoInteractions(featureService, modelClient, publisher);
        verify(assessments, never()).save(any());
    }
}
