package com.example.fraud.ingestion.service;

/** The transaction cannot be accepted (for example it carries card-number-like data). */
public class RejectedTransactionException extends RuntimeException {

    public RejectedTransactionException(String message) {
        super(message);
    }
}
