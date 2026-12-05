package com.ecommerce.analytics.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ecommerce.analytics.config.AppConfig;
import com.ecommerce.analytics.config.SecurityConfig;
import com.ecommerce.analytics.service.AnalyticsService;

@WebMvcTest(AnalyticsController.class)
@Import({SecurityConfig.class, AppConfig.class})
class AnalyticsControllerTest {

    private static final String EVENT = """
            {"orderId":100,"userId":7,"items":[{"productId":10,"quantity":2,"unitPrice":9.50}],
             "totalAmount":19.00,"currency":"USD","placedAt":"2026-03-15T10:00:00Z"}
            """;

    @Autowired private MockMvc mockMvc;
    @MockitoBean private AnalyticsService analyticsService;

    @Test
    void shouldAcceptOrderPlacedEventFromService() throws Exception {
        mockMvc.perform(post("/api/v1/analytics/events/order-placed")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SERVICE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EVENT))
                .andExpect(status().isAccepted());
        verify(analyticsService).recordOrderPlaced(any());
    }

    @Test
    void shouldRejectEventWithoutItems() throws Exception {
        mockMvc.perform(post("/api/v1/analytics/events/order-placed")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SERVICE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":100,"userId":7,"items":[],"totalAmount":0,"currency":"USD",
                                 "placedAt":"2026-03-15T10:00:00Z"}
                                """))
                .andExpect(status().isBadRequest());
        verify(analyticsService, never()).recordOrderPlaced(any());
    }

    @Test
    void shouldReturn400WhenLimitIsOutOfRange() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/products/top")
                        .param("from", "2026-01-01").param("to", "2026-01-31").param("limit", "500")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldForbidCustomersFromReports() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/sales/daily")
                        .param("from", "2026-01-01").param("to", "2026-01-31")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());
    }
}
