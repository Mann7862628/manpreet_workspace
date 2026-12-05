package com.example.fraud.scoring.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.fraud.common.event.Decision;
import com.example.fraud.scoring.repository.RiskAssessment;
import com.example.fraud.scoring.service.ScoringService;

@WebMvcTest(ScoringController.class)
class ScoringControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private ScoringService scoringService;

    @Test
    void shouldReturnDecisionAndMaskIpBeforeScoring() throws Exception {
        var assessment = new RiskAssessment(UUID.randomUUID(), UUID.randomUUID(), "ext-1", 0.35, 0.8, 0.62,
                Decision.REVIEW, "fraud-model:3", "rs-abc", false, List.of("HIGH_VELOCITY_1H", "MODEL_SCORE_HIGH"),
                12, Instant.parse("2026-12-01T10:00:00Z"));
        when(scoringService.score(any())).thenReturn(assessment);

        mockMvc.perform(post("/api/v1/score").contentType(MediaType.APPLICATION_JSON).content("""
                        {"externalId":"ext-1","accountId":"acct-1","amount":"250.00","currency":"USD",
                         "channel":"WEB","ipAddress":"203.0.113.99","occurredAt":"2026-12-01T10:00:00Z"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("REVIEW"))
                .andExpect(jsonPath("$.reasons[0]").value("HIGH_VELOCITY_1H"))
                .andExpect(jsonPath("$.modelVersion").value("fraud-model:3"))
                .andExpect(jsonPath("$.rulesetVersion").value("rs-abc"));

        verify(scoringService).score(argThat(in -> "203.0.113.0".equals(in.maskedIpAddress())));
    }

    @Test
    void shouldRejectInvalidRequestWithProblemDetail() throws Exception {
        mockMvc.perform(post("/api/v1/score").contentType(MediaType.APPLICATION_JSON).content("""
                        {"externalId":"ext-1","accountId":"acct-1","amount":"-1","currency":"usd",
                         "channel":"WEB","occurredAt":"2026-12-01T10:00:00Z"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"))
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.errors.currency").exists());
        verify(scoringService, never()).score(any());
    }
}
