package com.ecommerce.order.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.ecommerce.order.config.ServiceTokenProvider;
import com.ecommerce.order.config.ServicesProperties;
import com.ecommerce.order.dto.ReservationRequest;
import com.ecommerce.order.exception.ConflictException;

class InventoryClientTest {

    private MockRestServiceServer server;
    private InventoryClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        ServiceTokenProvider tokens = mock(ServiceTokenProvider.class);
        when(tokens.serviceToken()).thenReturn("svc-token");
        client = new InventoryClient(builder, new ServicesProperties("http://inventory", null, null), tokens);
    }

    @Test
    void shouldSendServiceTokenAndReadReservation() {
        server.expect(requestTo("http://inventory/api/v1/stock/reservations"))
                .andExpect(header("Authorization", "Bearer svc-token"))
                .andRespond(withSuccess("""
                        {"orderId":1,"items":[{"productId":10,"quantity":2,"unitPrice":9.50,"currency":"USD"}]}
                        """, MediaType.APPLICATION_JSON));

        var response = client.reserve(1L, List.of(new ReservationRequest.Item(10L, 2)));

        assertThat(response.items()).singleElement()
                .satisfies(i -> assertThat(i.unitPrice()).isEqualByComparingTo("9.50"));
        server.verify();
    }

    @Test
    void shouldTranslateConflictIntoConflictExceptionWithDetail() {
        server.expect(requestTo("http://inventory/api/v1/stock/reservations"))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body("""
                                {"status":409,"title":"Conflict","detail":"Insufficient stock for product 10"}
                                """));

        assertThatThrownBy(() -> client.reserve(1L, List.of(new ReservationRequest.Item(10L, 2))))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Insufficient stock for product 10");
    }
}
