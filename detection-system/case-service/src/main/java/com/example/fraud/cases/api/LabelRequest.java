package com.example.fraud.cases.api;

import java.util.UUID;

import com.example.fraud.common.event.LabelSource;
import com.example.fraud.common.event.LabelValue;

import jakarta.validation.constraints.NotNull;

public record LabelRequest(@NotNull UUID transactionId, @NotNull LabelValue label, @NotNull LabelSource source) {
}
