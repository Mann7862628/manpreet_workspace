package com.example.fraud.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import com.example.fraud.common.event.Channel;
import com.example.fraud.common.event.TransactionEvent;
import com.example.fraud.common.event.Topics;
import com.example.fraud.ingestion.api.TransactionIntakeRequest;

class TransactionIntakeServiceTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, TransactionEvent> kafka = mock(KafkaTemplate.class);
    private final TransactionIntakeService service = new TransactionIntakeService(kafka);

    @Test
    void shouldPublishRawEventKeyedByAccount() {
        var response = service.accept(request("dev-1"));

        ArgumentCaptor<TransactionEvent> captor = ArgumentCaptor.forClass(TransactionEvent.class);
        verify(kafka).send(eq(Topics.TRANSACTIONS_RAW), eq("acct-1"), captor.capture());
        assertThat(captor.getValue().transactionId()).isEqualTo(response.transactionId());
        assertThat(captor.getValue().receivedAt()).isNull();
        assertThat(captor.getValue().schemaVersion()).isEqualTo(1);
    }

    @Test
    void shouldRejectCardNumberInIdentifiers() {
        assertThatThrownBy(() -> service.accept(request("4111111111111111")))
                .isInstanceOf(RejectedTransactionException.class);
        verify(kafka, never()).send(anyString(), anyString(), any());
    }

    private static TransactionIntakeRequest request(String deviceId) {
        return new TransactionIntakeRequest("ext-1", "acct-1", "m-1", new BigDecimal("10.00"), "USD", Channel.WEB,
                deviceId, "203.0.113.5", "US", Instant.parse("2026-12-01T10:00:00Z"));
    }
}
