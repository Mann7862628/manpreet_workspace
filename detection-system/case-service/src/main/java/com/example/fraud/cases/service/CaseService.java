package com.example.fraud.cases.service;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.fraud.cases.config.CaseProperties;
import com.example.fraud.cases.domain.CaseStatus;
import com.example.fraud.cases.domain.Resolution;
import com.example.fraud.cases.messaging.LabelPublisher;
import com.example.fraud.cases.repository.FraudCase;
import com.example.fraud.cases.repository.FraudCaseRepository;
import com.example.fraud.cases.repository.Label;
import com.example.fraud.cases.repository.LabelRepository;
import com.example.fraud.common.event.LabelSource;
import com.example.fraud.common.event.LabelValue;
import com.example.fraud.common.event.RiskDecisionEvent;

@Service
public class CaseService {

    private static final Logger log = LoggerFactory.getLogger(CaseService.class);

    private final FraudCaseRepository caseRepository;
    private final LabelRepository labelRepository;
    private final LabelPublisher labelPublisher;
    private final CaseProperties properties;
    private final Clock clock;

    public CaseService(FraudCaseRepository caseRepository, LabelRepository labelRepository,
            LabelPublisher labelPublisher, CaseProperties properties, Clock clock) {
        this.caseRepository = caseRepository;
        this.labelRepository = labelRepository;
        this.labelPublisher = labelPublisher;
        this.properties = properties;
        this.clock = clock;
    }

    /** Opens a case if the decision requires review. Idempotent on assessmentId (events may be redelivered). */
    @Transactional
    public Optional<FraudCase> openIfNeeded(RiskDecisionEvent event) {
        if (!properties.openFor().contains(event.decision()) || caseRepository.existsByAssessmentId(event.assessmentId())) {
            return Optional.empty();
        }
        var fraudCase = new FraudCase(UUID.randomUUID(), event.assessmentId(), event.transactionId(),
                event.accountId(), event.decision(), event.finalScore(), event.reasons(), clock.instant());
        log.info("Opened case {} for transaction {} ({})", fraudCase.getId(), event.transactionId(), event.decision());
        return Optional.of(caseRepository.save(fraudCase));
    }

    @Transactional(readOnly = true)
    public Page<FraudCase> list(CaseStatus status, Pageable pageable) {
        return status == null ? caseRepository.findAll(pageable) : caseRepository.findByStatus(status, pageable);
    }

    @Transactional(readOnly = true)
    public FraudCase get(UUID id) {
        return caseRepository.findById(id).orElseThrow(() -> new NotFoundException("Case " + id + " not found"));
    }

    @Transactional
    public FraudCase assign(UUID id, String assignee) {
        FraudCase c = get(id);
        try {
            c.assign(assignee, clock.instant());
        } catch (IllegalStateException ex) {
            throw new ConflictException(ex.getMessage());
        }
        return c;
    }

    /** Closes the case; FRAUD/LEGIT also records an ANALYST label and publishes it to cases.labels. */
    @Transactional
    public FraudCase resolve(UUID id, Resolution resolution, String notes) {
        FraudCase c = get(id);
        try {
            c.resolve(resolution, notes, clock.instant());
        } catch (IllegalStateException ex) {
            throw new ConflictException(ex.getMessage());
        }
        resolution.toLabel().ifPresent(value -> recordLabel(c.getTransactionId(), c.getId(), value, LabelSource.ANALYST));
        return c;
    }

    /** Labels from outside the case flow, e.g. chargebacks or customer reports. */
    @Transactional
    public Label recordLabel(UUID transactionId, UUID caseId, LabelValue value, LabelSource source) {
        var label = labelRepository.save(new Label(UUID.randomUUID(), transactionId, caseId, value, source,
                clock.instant()));
        labelPublisher.publish(label);
        return label;
    }
}
