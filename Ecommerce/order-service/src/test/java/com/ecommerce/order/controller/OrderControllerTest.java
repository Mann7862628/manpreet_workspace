package com.ecommerce.order.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ecommerce.order.config.AppConfig;
import com.ecommerce.order.config.SecurityConfig;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.exception.NotFoundException;
import com.ecommerce.order.service.OrderService;

@WebMvcTest(OrderController.class)
@Import({SecurityConfig.class, AppConfig.class})
class OrderControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private OrderService orderService;

    private static final OrderResponse ORDER = new OrderResponse(100L, 7L, "CONFIRMED", new BigDecimal("19.00"), "USD",
            "1 Main St", Instant.parse("2026-01-01T10:00:00Z"), List.of(), List.of());

    @Test
    void shouldPlaceOrderForUserInToken() throws Exception {
        when(orderService.placeOrder(eq(7L), any())).thenReturn(ORDER);

        mockMvc.perform(post("/api/v1/orders")
                        .with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shippingAddress":"1 Main St"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/orders/100"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void shouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/orders/100")).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn404ForSomeoneElsesOrder() throws Exception {
        when(orderService.getOrder(100L, 7L, false)).thenThrow(new NotFoundException("Order", 100L));

        mockMvc.perform(get("/api/v1/orders/100").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldPassAdminFlagFromRole() throws Exception {
        when(orderService.getOrder(100L, 1L, true)).thenReturn(ORDER);

        mockMvc.perform(get("/api/v1/orders/100")
                        .with(jwt().jwt(j -> j.subject("1")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
        verify(orderService).getOrder(100L, 1L, true);
    }
}
