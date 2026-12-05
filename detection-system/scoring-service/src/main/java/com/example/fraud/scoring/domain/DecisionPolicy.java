package com.example.fraud.scoring.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

import org.springframework.stereotype.Component;

import com.example.fraud.common.event.Decision;
import com.example.fraud.scoring.config.ScoringProperties;

/**
 * Combines the rule score and the model score into the final decision.
 * <ul>
 * <li>Model available: finalScore = wRules * ruleScore + wModel * modelScore (weights normalised to sum to 1).</li>
 * <li>Model unavailable: rules-only, finalScore = ruleScore, reason MODEL_UNAVAILABLE.</li>
 * <li>Thresholds are inclusive: score >= decline -> DECLINE, score >= review -> REVIEW.</li>
 * <li>Rule actions are floors: a REVIEW rule never lets the result be APPROVE, a DECLINE rule forces DECLINE.</li>
 * </ul>
 */
@Component
public class DecisionPolicy {

    private final ScoringProperties properties;

    public DecisionPolicy(ScoringProperties properties) {
        this.properties = properties;
    }

    public DecisionOutcome decide(RuleEvaluation rules, OptionalDouble modelScore) {
        var thresholds = properties.thresholds();
        List<String> reasons = new ArrayList<>(rules.reasons());
        double finalScore;
        boolean fallback = modelScore.isEmpty();
        if (fallback) {
            finalScore = rules.score();
            reasons.add(ReasonCodes.MODEL_UNAVAILABLE);
        } else {
            double wr = properties.weights().rules();
            double wm = properties.weights().model();
            double total = wr + wm;
            double model = modelScore.getAsDouble();
            finalScore = total == 0 ? model : (wr * rules.score() + wm * model) / total;
            if (model >= thresholds.review()) {
                reasons.add(ReasonCodes.MODEL_SCORE_HIGH);
            }
        }
        finalScore = clamp(finalScore);

        Decision decision;
        if (finalScore >= thresholds.decline()) {
            decision = Decision.DECLINE;
        } else if (finalScore >= thresholds.review()) {
            decision = Decision.REVIEW;
        } else {
            decision = Decision.APPROVE;
        }
        decision = switch (rules.strongestAction()) {
            case DECLINE -> Decision.DECLINE;
            case REVIEW -> decision == Decision.APPROVE ? Decision.REVIEW : decision;
            case SCORE -> decision;
        };
        return new DecisionOutcome(finalScore, decision, List.copyOf(reasons), fallback);
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
