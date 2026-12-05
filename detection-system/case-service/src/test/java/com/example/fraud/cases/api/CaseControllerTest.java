package com.example.fraud.cases.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

import com.example.fraud.cases.domain.Resolution;
import com.example.fraud.cases.repository.FraudCase;
import com.example.fraud.cases.service.CaseService;
import com.example.fraud.cases.service.ConflictException;
import com.example.fraud.cases.service.NotFoundException;
import com.example.fraud.common.event.Decision;

@WebMvcTest(CaseController.class)
class CaseControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private CaseService caseService;

    private static FraudCase sample() {
        return new FraudCase(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "acct-1", Decision.REVIEW,
                0.6, List.of("HIGH_VELOCITY_1H"), Instant.parse("2026-12-01T10:00:00Z"));
    }

    @Test
    void shouldReturnCase() throws Exception {
        var c = sample();
        when(caseService.get(c.getId())).thenReturn(c);

        mockMvc.perform(get("/api/v1/cases/{id}", c.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.reasons[0]").value("HIGH_VELOCITY_1H"));
    }

    @Test
    void shouldReturn404ProblemForUnknownCase() throws Exception {
        UUID id = UUID.randomUUID();
        when(caseService.get(id)).thenThrow(new NotFoundException("Case " + id + " not found"));

        mockMvc.perform(get("/api/v1/cases/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not found"));
    }

    @Test
    void shouldResolveCase() throws Exception {
        var c = sample();
        when(caseService.resolve(eq(c.getId()), eq(Resolution.FRAUD), any())).thenReturn(c);

        mockMvc.perform(post("/api/v1/cases/{id}/resolve", c.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolution\":\"FRAUD\",\"notes\":\"chargeback received\"}"))
                .andExpect(status().isOk());
        verify(caseService).resolve(c.getId(), Resolution.FRAUD, "chargeback received");
    }

    @Test
    void shouldReturn409WhenResolvingClosedCase() throws Exception {
        UUID id = UUID.randomUUID();
        when(caseService.resolve(eq(id), any(), any())).thenThrow(new ConflictException("already closed"));

        mockMvc.perform(post("/api/v1/cases/{id}/resolve", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolution\":\"LEGIT\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldRejectAssignWithoutAssignee() throws Exception {
        mockMvc.perform(post("/api/v1/cases/{id}/assign", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.assignee").exists());
        verify(caseService, never()).assign(any(), any());
    }
}
