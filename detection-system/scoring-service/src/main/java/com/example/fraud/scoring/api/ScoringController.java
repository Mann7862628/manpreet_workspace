package com.example.fraud.scoring.api;

import java.util.UUID;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.fraud.common.pii.PiiMasking;
import com.example.fraud.scoring.domain.TransactionInput;
import com.example.fraud.scoring.service.ScoringService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class ScoringController {

    private final ScoringService scoringService;

    public ScoringController(ScoringService scoringService) {
        this.scoringService = scoringService;
    }

    @PostMapping("/score")
    public ScoreResponse score(@Valid @RequestBody ScoreRequest request) {
        var input = new TransactionInput(UUID.randomUUID(), request.externalId(), request.accountId(),
                request.merchantId(), request.amount(), request.currency(), request.channel(), request.deviceId(),
                PiiMasking.maskIp(request.ipAddress()), request.country(), request.occurredAt());
        return ScoreResponse.from(scoringService.score(input));
    }
}
