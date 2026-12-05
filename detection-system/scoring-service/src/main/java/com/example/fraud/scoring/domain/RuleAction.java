package com.example.fraud.scoring.domain;

/** What a triggered rule does besides adding its weight. */
public enum RuleAction {
    /** Only contributes its weight to the rule score. */
    SCORE,
    /** Forces at least REVIEW. */
    REVIEW,
    /** Forces DECLINE. */
    DECLINE
}
