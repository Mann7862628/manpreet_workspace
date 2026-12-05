package com.example.fraud.scoring.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.OptionalDouble;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.example.fraud.common.event.Decision;
import com.example.fraud.scoring.TestData;

class DecisionPolicyTest {

    private final DecisionPolicy policy = new DecisionPolicy(TestData.properties());

    private static RuleEvaluation rules(double score, RuleAction action, String... reasons) {
        return new RuleEvaluation(score, List.of(reasons), action, "rs-test");
    }

    @Test
    void shouldBlendRuleAndModelScores() {
        var out = policy.decide(rules(0.5, RuleAction.SCORE), OptionalDouble.of(0.25));

        assertThat(out.finalScore()).isCloseTo(0.4 * 0.5 + 0.6 * 0.25, within(1e-9));
        assertThat(out.decision()).isEqualTo(Decision.APPROVE);
        assertThat(out.modelFallback()).isFalse();
    }

    @ParameterizedTest(name = "final score {0} -> {1}")
    @CsvSource({"0.0, APPROVE", "0.4999, APPROVE", "0.50, REVIEW", "0.8499, REVIEW", "0.85, DECLINE", "1.0, DECLINE"})
    void shouldApplyInclusiveThresholds(double score, Decision expected) {
        // rules-only so finalScore == rule score exactly
        assertThat(policy.decide(rules(score, RuleAction.SCORE), OptionalDouble.empty()).decision())
                .isEqualTo(expected);
    }

    @Test
    void shouldFallBackToRulesOnlyAndRecordReasonWhenModelUnavailable() {
        var out = policy.decide(rules(0.35, RuleAction.SCORE, "HIGH_VELOCITY_1H"), OptionalDouble.empty());

        assertThat(out.finalScore()).isEqualTo(0.35);
        assertThat(out.modelFallback()).isTrue();
        assertThat(out.reasons()).containsExactly("HIGH_VELOCITY_1H", ReasonCodes.MODEL_UNAVAILABLE);
    }

    @Test
    void shouldEnforceReviewFloorFromRuleAction() {
        var out = policy.decide(rules(0.1, RuleAction.REVIEW, "NEW_DEVICE_HIGH_AMOUNT"), OptionalDouble.of(0.0));

        assertThat(out.decision()).isEqualTo(Decision.REVIEW);
    }

    @Test
    void shouldNotDowngradeDeclineWhenRuleActionIsReview() {
        var out = policy.decide(rules(1.0, RuleAction.REVIEW), OptionalDouble.of(1.0));

        assertThat(out.decision()).isEqualTo(Decision.DECLINE);
    }

    @Test
    void shouldForceDeclineFromRuleAction() {
        var out = policy.decide(rules(0.0, RuleAction.DECLINE, "BLOCKLIST"), OptionalDouble.of(0.0));

        assertThat(out.decision()).isEqualTo(Decision.DECLINE);
    }

    @Test
    void shouldAddModelReasonWhenModelScoreIsHigh() {
        var out = policy.decide(rules(0.0, RuleAction.SCORE), OptionalDouble.of(0.9));

        assertThat(out.reasons()).containsExactly(ReasonCodes.MODEL_SCORE_HIGH);
        assertThat(out.finalScore()).isCloseTo(0.54, within(1e-9));
        assertThat(out.decision()).isEqualTo(Decision.REVIEW);
    }
}
