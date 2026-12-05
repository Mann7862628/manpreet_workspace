package com.example.fraud.scoring.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.expression.MapAccessor;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import org.springframework.stereotype.Component;

/**
 * Evaluates rule expressions (SpEL, read-only, no type or method access) against the feature variables.
 * A rule whose expression fails or is not boolean is skipped and logged; it never fails the scoring call.
 */
@Component
public class RuleEngine {

    private static final Logger log = LoggerFactory.getLogger(RuleEngine.class);

    private final ExpressionParser parser = new SpelExpressionParser();
    private final Map<String, Expression> cache = new ConcurrentHashMap<>();

    public RuleEvaluation evaluate(List<RuleDefinition> rules, Features features) {
        Map<String, Object> vars = features.asRuleVariables();
        var context = SimpleEvaluationContext.forPropertyAccessors(new MapAccessor()).build();
        double score = 0.0;
        List<String> reasons = new ArrayList<>();
        RuleAction strongest = RuleAction.SCORE;
        for (RuleDefinition rule : rules) {
            if (triggered(rule, context, vars)) {
                score += rule.weight();
                reasons.add(rule.code());
                if (rule.action().ordinal() > strongest.ordinal()) {
                    strongest = rule.action();
                }
            }
        }
        return new RuleEvaluation(Math.min(1.0, score), List.copyOf(reasons), strongest, rulesetVersion(rules));
    }

    private boolean triggered(RuleDefinition rule, SimpleEvaluationContext context, Map<String, Object> vars) {
        try {
            Expression expr = cache.computeIfAbsent(rule.code() + "@" + rule.version(),
                    k -> parser.parseExpression(rule.expression()));
            Boolean result = expr.getValue(context, vars, Boolean.class);
            return Boolean.TRUE.equals(result);
        } catch (RuntimeException ex) {
            log.warn("Rule {} v{} could not be evaluated and was skipped: {}", rule.code(), rule.version(),
                    ex.getMessage());
            return false;
        }
    }

    /** Stable id of the rule set: hash of code:version:weight:action for every rule, sorted by code. */
    static String rulesetVersion(List<RuleDefinition> rules) {
        StringBuilder sb = new StringBuilder();
        rules.stream().sorted(Comparator.comparing(RuleDefinition::code))
                .forEach(r -> sb.append(r.code()).append(':').append(r.version()).append(':')
                        .append(r.weight()).append(':').append(r.action()).append(';'));
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return "rs-" + HexFormat.of().formatHex(hash, 0, 4);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
