package com.example.fraud.scoring.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.fraud.common.pii.PiiMasking;
import com.example.fraud.scoring.client.ModelClient;
import com.example.fraud.scoring.domain.DecisionPolicy;
import com.example.fraud.scoring.domain.RuleDefinition;
import com.example.fraud.scoring.domain.RuleEngine;
import com.example.fraud.scoring.domain.TransactionInput;
import com.example.fraud.scoring.features.FeatureService;
import com.example.fraud.scoring.messaging.DecisionPublisher;
import com.example.fraud.scoring.repository.RiskAssessment;
import com.example.fraud.scoring.repository.RiskAssessmentRepository;
import com.example.fraud.scoring.repository.Rule;
import com.example.fraud.scoring.repository.RuleRepository;
import com.example.fraud.scoring.repository.TransactionRecord;
import com.example.fraud.scoring.repository.TransactionRecordRepository;

/**
 * Orchestrates scoring: features -> rules -> model (with rules-only fallback) -> decision -> persist -> publish.
 * Idempotent on externalId.
 */
@Service
public class ScoringService {

    public static final String RULES_ONLY_MODEL_VERSION = "rules-only";

    private static final Logger log = LoggerFactory.getLogger(ScoringService.class);

    private final FeatureService featureService;
    private final RuleRepository ruleRepository;
    private final RuleEngine ruleEngine;
    private final ModelClient modelClient;
    private final DecisionPolicy decisionPolicy;
    private final TransactionRecordRepository transactionRepository;
    private final RiskAssessmentRepository assessmentRepository;
    private final DecisionPublisher decisionPublisher;
    private final TransactionTemplate tx;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public ScoringService(FeatureService featureService, RuleRepository ruleRepository, RuleEngine ruleEngine,
            ModelClient modelClient, DecisionPolicy decisionPolicy, TransactionRecordRepository transactionRepository,
            RiskAssessmentRepository assessmentRepository, DecisionPublisher decisionPublisher,
            TransactionTemplate tx, Clock clock) {
        this.featureService = featureService;
        this.ruleRepository = ruleRepository;
        this.ruleEngine = ruleEngine;
        this.modelClient = modelClient;
        this.decisionPolicy = decisionPolicy;
        this.transactionRepository = transactionRepository;
        this.assessmentRepository = assessmentRepository;
        this.decisionPublisher = decisionPublisher;
        this.tx = tx;
        this.clock = clock;
    }

    public RiskAssessment score(TransactionInput txn) {
        var existing = assessmentRepository.findByExternalId(txn.externalId());
        if (existing.isPresent()) {
            return existing.get();
        }
        Instant started = clock.instant();

        var features = featureService.computeAndRecord(txn);
        List<RuleDefinition> rules = ruleRepository.findByEnabledTrueOrderByCodeAsc().stream()
                .map(Rule::toDefinition).toList();
        var ruleResult = ruleEngine.evaluate(rules, features);
        var model = modelClient.score(txn.transactionId(), features);
        var outcome = decisionPolicy.decide(ruleResult,
                model.map(m -> OptionalDouble.of(m.score())).orElseGet(OptionalDouble::empty));

        Instant finished = clock.instant();
        var assessment = new RiskAssessment(UUID.randomUUID(), txn.transactionId(), txn.externalId(),
                ruleResult.score(), model.map(ModelClient.ModelScore::score).orElse(null), outcome.finalScore(),
                outcome.decision(), model.map(ModelClient.ModelScore::version).orElse(RULES_ONLY_MODEL_VERSION),
                ruleResult.rulesetVersion(), outcome.modelFallback(), outcome.reasons(),
                Duration.between(started, finished).toMillis(), finished);

        try {
            tx.executeWithoutResult(status -> {
                transactionRepository.save(TransactionRecord.from(txn, started));
                assessmentRepository.save(assessment);
            });
        } catch (DataIntegrityViolationException ex) {
            // Concurrent request for the same externalId won the race; return its result.
            return assessmentRepository.findByExternalId(txn.externalId()).orElseThrow(() -> ex);
        }
        if (outcome.modelFallback()) {
            log.warn("Transaction {} scored rules-only (model unavailable)", txn.transactionId());
        }
        log.info("Scored transaction {} account {} -> {} ({})", txn.transactionId(),
                PiiMasking.maskId(txn.accountId()), outcome.decision(), outcome.reasons());
        decisionPublisher.publish(assessment, txn);
        return assessment;
    }
}
