package com.example.fraud.scoring.domain;

import java.util.List;

import com.example.fraud.common.event.Decision;

public record DecisionOutcome(double finalScore, Decision decision, List<String> reasons, boolean modelFallback) {
}
