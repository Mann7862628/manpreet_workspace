package com.example.fraud.scoring.domain;

/** Reason codes produced by the decision policy itself (rule reason codes come from the rules table). */
public final class ReasonCodes {

    public static final String MODEL_UNAVAILABLE = "MODEL_UNAVAILABLE";
    public static final String MODEL_SCORE_HIGH = "MODEL_SCORE_HIGH";

    private ReasonCodes() {
    }
}
