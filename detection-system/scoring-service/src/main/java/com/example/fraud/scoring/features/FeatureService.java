package com.example.fraud.scoring.features;

import java.time.Duration;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;

import com.example.fraud.scoring.config.ScoringProperties;
import com.example.fraud.scoring.domain.Features;
import com.example.fraud.scoring.domain.TransactionInput;
import com.example.fraud.scoring.repository.Account;
import com.example.fraud.scoring.repository.AccountRepository;

/** Computes the feature vector for a transaction and records it in the online feature store. */
@Service
public class FeatureService {

    private final VelocityStore velocityStore;
    private final AccountRepository accountRepository;
    private final ScoringProperties properties;

    public FeatureService(VelocityStore velocityStore, AccountRepository accountRepository,
            ScoringProperties properties) {
        this.velocityStore = velocityStore;
        this.accountRepository = accountRepository;
        this.properties = properties;
    }

    public Features computeAndRecord(TransactionInput txn) {
        var cfg = properties.features();
        var shortWindow = velocityStore.recordAndGetPrior(txn.accountId(), label(cfg.shortWindow()),
                cfg.shortWindow(), txn.amount());
        var longWindow = velocityStore.recordAndGetPrior(txn.accountId(), label(cfg.longWindow()),
                cfg.longWindow(), txn.amount());
        // No device id means no signal, not a new device.
        boolean newDevice = txn.deviceId() != null
                && velocityStore.rememberDevice(txn.accountId(), txn.deviceId(), cfg.deviceMemory());

        Account account = accountRepository.findById(txn.accountId()).orElse(null);
        Boolean foreign = account == null || account.getCountry() == null || txn.country() == null
                ? null : !account.getCountry().equalsIgnoreCase(txn.country());
        Integer ageDays = account == null ? null
                : (int) Math.max(0, ChronoUnit.DAYS.between(account.getCreatedAt(), txn.occurredAt()));

        return new Features(txn.amount(), shortWindow.count(), longWindow.count(), longWindow.amountSum(),
                newDevice, foreign, ageDays, txn.channel());
    }

    /** "1h", "24h", "90m" etc. Used as the window part of the Redis key. */
    static String label(Duration d) {
        if (d.toMinutesPart() == 0 && d.toSecondsPart() == 0) {
            return d.toHours() + "h";
        }
        return d.toMinutes() + "m";
    }
}
