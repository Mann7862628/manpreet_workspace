package com.ecommerce.inventory.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ecommerce.inventory.config.AppConfig;
import com.ecommerce.inventory.config.SecurityConfig;
import com.ecommerce.inventory.dto.ProductResponse;
import com.ecommerce.inventory.dto.ReservationResponse;
import com.ecommerce.inventory.exception.ConflictException;
import com.ecommerce.inventory.service.CatalogService;
import com.ecommerce.inventory.service.StockService;

@WebMvcTest({StockController.class, ProductController.class})
@Import({SecurityConfig.class, AppConfig.class})
class StockControllerTest {

    private static final String RESERVATION = """
            {"orderId":99,"items":[{"productId":10,"quantity":2}]}
            """;

    @Autowired private MockMvc mockMvc;
    @MockitoBean private StockService stockService;
    @MockitoBean private CatalogService catalogService;

    @Test
    void shouldAllowAnonymousProductRead() throws Exception {
        when(catalogService.getProduct(10L)).thenReturn(
                new ProductResponse(10L, "SKU-10", "Mug", null, new BigDecimal("9.50"), "USD", null, true));

        mockMvc.perform(get("/api/v1/products/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("SKU-10"));
    }

    @Test
    void shouldForbidCustomerFromReservingStock() throws Exception {
        mockMvc.perform(post("/api/v1/stock/reservations")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(RESERVATION))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReserveStockForServiceCaller() throws Exception {
        when(stockService.reserve(any())).thenReturn(new ReservationResponse(99L,
                List.of(new ReservationResponse.Item(10L, 2, new BigDecimal("9.50"), "USD"))));

        mockMvc.perform(post("/api/v1/stock/reservations")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SERVICE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(RESERVATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].unitPrice").value(9.50));
    }

    @Test
    void shouldReturn409WhenStockIsInsufficient() throws Exception {
        when(stockService.reserve(any())).thenThrow(new ConflictException("Insufficient stock for product 10"));

        mockMvc.perform(post("/api/v1/stock/reservations")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SERVICE")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(RESERVATION))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Insufficient stock for product 10"));
    }
}
