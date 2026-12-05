package com.example.fraud.scoring.domain;

import static com.example.fraud.scoring.TestData.features;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.fraud.common.event.Channel;

class RuleEngineTest {

    private final RuleEngine engine = new RuleEngine();

    private static RuleDefinition rule(String code, String expr, double weight, RuleAction action) {
        return new RuleDefinition(code, expr, weight, action, 1);
    }

    @Test
    void shouldSumWeightsOfTriggeredRulesAndListReasons() {
        var rules = List.of(
                rule("HIGH_VELOCITY_1H", "txnCount1h > 5", 0.35, RuleAction.SCORE),
                rule("NEW_DEVICE_HIGH_AMOUNT", "newDevice and amount > 1000", 0.40, RuleAction.REVIEW),
                rule("VERY_HIGH_AMOUNT", "amount > 10000", 0.50, RuleAction.REVIEW));

        var result = engine.evaluate(rules, features("1500.00", 6, true));

        assertThat(result.score()).isEqualTo(0.75, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(result.reasons()).containsExactly("HIGH_VELOCITY_1H", "NEW_DEVICE_HIGH_AMOUNT");
        assertThat(result.strongestAction()).isEqualTo(RuleAction.REVIEW);
    }

    @Test
    void shouldTreatThresholdAsExclusiveForGreaterThan() {
        var rules = List.of(rule("VERY_HIGH_AMOUNT", "amount > 10000", 0.5, RuleAction.REVIEW));

        assertThat(engine.evaluate(rules, features("10000.0000", 0, false)).reasons()).isEmpty();
        assertThat(engine.evaluate(rules, features("10000.0001", 0, false)).reasons())
                .containsExactly("VERY_HIGH_AMOUNT");
    }

    @Test
    void shouldCapRuleScoreAtOne() {
        var rules = List.of(
                rule("A", "true", 0.7, RuleAction.SCORE),
                rule("B", "true", 0.7, RuleAction.SCORE));

        assertThat(engine.evaluate(rules, features("1", 0, false)).score()).isEqualTo(1.0);
    }

    @Test
    void shouldSkipBrokenOrNonBooleanRulesWithoutFailing() {
        var rules = List.of(
                rule("BROKEN", "amount >>> 3", 0.5, RuleAction.DECLINE),
                rule("NOT_BOOLEAN", "amount", 0.5, RuleAction.DECLINE),
                rule("UNKNOWN_VAR", "doesNotExist > 1", 0.5, RuleAction.DECLINE),
                rule("TYPE_ACCESS", "T(java.lang.Runtime).getRuntime() != null", 0.5, RuleAction.DECLINE),
                rule("OK", "txnCount1h >= 0", 0.1, RuleAction.SCORE));

        var result = engine.evaluate(rules, features("1", 0, false));

        assertThat(result.reasons()).containsExactly("OK");
        assertThat(result.strongestAction()).isEqualTo(RuleAction.SCORE);
    }

    @Test
    void shouldHandleMissingFeaturesAsNull() {
        var f = new Features(new BigDecimal("600"), 0, 0, BigDecimal.ZERO, false, null, null, Channel.MOBILE);
        var rules = List.of(
                rule("FOREIGN_COUNTRY", "foreignCountry == true", 0.2, RuleAction.SCORE),
                rule("NEW_ACCOUNT_HIGH_AMOUNT", "accountAgeDays != null and accountAgeDays < 7 and amount > 500",
                        0.3, RuleAction.SCORE),
                rule("MOBILE", "channel == 'MOBILE'", 0.1, RuleAction.SCORE));

        assertThat(engine.evaluate(rules, f).reasons()).containsExactly("MOBILE");
    }

    @Test
    void shouldProduceStableRulesetVersionIndependentOfOrder() {
        var a = rule("A", "true", 0.1, RuleAction.SCORE);
        var b = rule("B", "true", 0.2, RuleAction.SCORE);
        var bChanged = new RuleDefinition("B", "true", 0.3, RuleAction.SCORE, 2);

        assertThat(RuleEngine.rulesetVersion(List.of(a, b))).isEqualTo(RuleEngine.rulesetVersion(List.of(b, a)))
                .startsWith("rs-");
        assertThat(RuleEngine.rulesetVersion(List.of(a, bChanged)))
                .isNotEqualTo(RuleEngine.rulesetVersion(List.of(a, b)));
    }
}
