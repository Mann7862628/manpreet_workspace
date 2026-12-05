package com.example.fraud.scoring.domain;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import com.example.fraud.common.event.Channel;

/**
 * Feature vector for one transaction. Field set matches Features in contracts/openapi/model-service.v1.yaml.
 * Counts and sums cover transactions seen before this one.
 */
public record Features(
        BigDecimal amount,
        long txnCount1h,
        long txnCount24h,
        BigDecimal amountSum24h,
        boolean newDevice,
        Boolean foreignCountry,
        Integer accountAgeDays,
        Channel channel) {

    /** Variables visible to rule expressions, e.g. {@code amount > 1000 and newDevice}. */
    public Map<String, Object> asRuleVariables() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("amount", amount);
        vars.put("txnCount1h", txnCount1h);
        vars.put("txnCount24h", txnCount24h);
        vars.put("amountSum24h", amountSum24h);
        vars.put("newDevice", newDevice);
        vars.put("foreignCountry", foreignCountry);
        vars.put("accountAgeDays", accountAgeDays);
        vars.put("channel", channel.name());
        return vars;
    }
}
