package com.ecommerce.order.client;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.ecommerce.order.config.ServiceTokenProvider;
import com.ecommerce.order.config.ServicesProperties;
import com.ecommerce.order.dto.AuditEventRequest;
import com.ecommerce.order.dto.OrderPlacedEvent;

/**
 * Sends audit and analytics events. Best effort: failures are logged and never fail the order.
 * Replace with a message broker (outbox pattern) when guaranteed delivery is needed.
 */
@Component
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final RestClient auditClient;
    private final RestClient analyticsClient;
    private final ServiceTokenProvider serviceTokenProvider;

    public EventPublisher(RestClient.Builder builder, ServicesProperties services,
            ServiceTokenProvider serviceTokenProvider) {
        this.auditClient = builder.clone().baseUrl(services.auditUrl()).build();
        this.analyticsClient = builder.clone().baseUrl(services.analyticsUrl()).build();
        this.serviceTokenProvider = serviceTokenProvider;
    }

    public void audit(String action, Long orderId, String userId, Map<String, Object> details) {
        send(auditClient, "/api/v1/audit-events",
                new AuditEventRequest("order-service", action, "Order", String.valueOf(orderId), userId, details));
    }

    public void orderPlaced(OrderPlacedEvent event) {
        send(analyticsClient, "/api/v1/analytics/events/order-placed", event);
    }

    private void send(RestClient client, String path, Object body) {
        try {
            client.post()
                    .uri(path)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceTokenProvider.serviceToken())
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            log.warn("Could not send event to {}: {}", path, ex.getMessage());
        }
    }
}
