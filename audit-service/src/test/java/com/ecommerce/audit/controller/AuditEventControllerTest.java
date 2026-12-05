package com.ecommerce.audit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ecommerce.audit.config.AppConfig;
import com.ecommerce.audit.config.SecurityConfig;
import com.ecommerce.audit.dto.AuditEventRequest;
import com.ecommerce.audit.dto.AuditEventResponse;
import com.ecommerce.audit.service.AuditService;

@WebMvcTest(AuditEventController.class)
@Import({SecurityConfig.class, AppConfig.class})
class AuditEventControllerTest {

    private static final String EVENT = """
            {"service":"order-service","action":"ORDER_PLACED","entityType":"Order","entityId":"100","userId":"7"}
            """;

    @Autowired private MockMvc mockMvc;
    @MockitoBean private AuditService auditService;

    @Test
    void shouldAcceptEventsFromServices() throws Exception {
        when(auditService.record(any(AuditEventRequest.class))).thenReturn(
                new AuditEventResponse("1", "order-service", "ORDER_PLACED", "Order", "100", "7", Instant.now(), Map.of()));

        mockMvc.perform(post("/api/v1/audit-events")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SERVICE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EVENT))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldRejectEventsFromCustomers() throws Exception {
        mockMvc.perform(post("/api/v1/audit-events")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EVENT))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldLetOnlyAdminsSearch() throws Exception {
        mockMvc.perform(get("/api/v1/audit-events")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SERVICE"))))
                .andExpect(status().isForbidden());
    }
}
