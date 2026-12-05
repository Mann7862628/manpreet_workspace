package com.example.fraud.scoring.domain;

/** Immutable view of an enabled rule, decoupled from the JPA entity. */
public record RuleDefinition(String code, String expression, double weight, RuleAction action, int version) {
}
