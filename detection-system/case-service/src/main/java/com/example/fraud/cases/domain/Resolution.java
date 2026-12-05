package com.example.fraud.cases.domain;

import java.util.Optional;

import com.example.fraud.common.event.LabelValue;

public enum Resolution {
    FRAUD,
    LEGIT,
    UNKNOWN;

    /** The training label this resolution produces; UNKNOWN produces none. */
    public Optional<LabelValue> toLabel() {
        return switch (this) {
            case FRAUD -> Optional.of(LabelValue.FRAUD);
            case LEGIT -> Optional.of(LabelValue.LEGIT);
            case UNKNOWN -> Optional.empty();
        };
    }
}
