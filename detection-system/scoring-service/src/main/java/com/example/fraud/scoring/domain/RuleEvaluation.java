package com.example.fraud.scoring.domain;

import java.util.List;

/**
 * Result of running the rule set.
 *
 * @param score           sum of triggered weights, capped at 1.0
 * @param reasons         codes of triggered rules, in rule order
 * @param strongestAction most severe action among triggered rules
 * @param rulesetVersion  identifies the exact rule set used
 */
public record RuleEvaluation(double score, List<String> reasons, RuleAction strongestAction, String rulesetVersion) {
}
