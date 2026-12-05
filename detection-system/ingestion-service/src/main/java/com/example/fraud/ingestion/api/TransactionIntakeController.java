package com.example.fraud.ingestion.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.fraud.ingestion.service.TransactionIntakeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionIntakeController {

    private final TransactionIntakeService intakeService;

    public TransactionIntakeController(TransactionIntakeService intakeService) {
        this.intakeService = intakeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public TransactionIntakeResponse accept(@Valid @RequestBody TransactionIntakeRequest request) {
        return intakeService.accept(request);
    }
}
