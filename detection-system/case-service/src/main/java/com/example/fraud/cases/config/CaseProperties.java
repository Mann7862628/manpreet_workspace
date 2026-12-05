package com.example.fraud.cases.config;

import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import com.example.fraud.common.event.Decision;

/**
 * @param openFor decisions that open a review case. Default (confirm): REVIEW only.
 */
@ConfigurationProperties("fraud.cases")
public record CaseProperties(@DefaultValue("REVIEW") Set<Decision> openFor) {
}
