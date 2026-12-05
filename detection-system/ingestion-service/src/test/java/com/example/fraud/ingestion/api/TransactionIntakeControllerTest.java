package com.example.fraud.ingestion.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.fraud.ingestion.service.TransactionIntakeService;

@WebMvcTest(TransactionIntakeController.class)
class TransactionIntakeControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private TransactionIntakeService intakeService;

    @Test
    void shouldAcceptValidTransaction() throws Exception {
        UUID id = UUID.randomUUID();
        when(intakeService.accept(any())).thenReturn(new TransactionIntakeResponse(id, "ext-1"));

        mockMvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content("""
                        {"externalId":"ext-1","accountId":"acct-1","amount":"12.34","currency":"USD",
                         "channel":"WEB","occurredAt":"2026-12-01T10:00:00Z"}
                        """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.transactionId").value(id.toString()));
    }

    @Test
    void shouldReturnProblemDetailForInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content("""
                        {"externalId":"","accountId":"acct-1","amount":"12.34567","currency":"US",
                         "channel":"WEB","occurredAt":"2026-12-01T10:00:00Z"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.externalId").exists())
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.errors.currency").exists());
        verify(intakeService, never()).accept(any());
    }
}
