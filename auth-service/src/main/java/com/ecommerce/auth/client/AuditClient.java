package com.ecommerce.auth.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.ecommerce.auth.config.ServiceTokenProvider;
import com.ecommerce.auth.config.ServicesProperties;
import com.ecommerce.auth.dto.SecurityEventRequest;

/** Sends security events to audit-service. Failures are logged, never thrown: auditing must not block login. */
@Component
public class AuditClient {

    private static final Logger log = LoggerFactory.getLogger(AuditClient.class);

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;

    public AuditClient(RestClient.Builder builder, ServicesProperties services, ServiceTokenProvider serviceTokenProvider) {
        this.restClient = builder.baseUrl(services.auditUrl()).build();
        this.serviceTokenProvider = serviceTokenProvider;
    }

    public void securityEvent(String userId, String eventType, String ipAddress, String userAgent) {
        try {
            restClient.post()
                    .uri("/api/v1/security-events")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceTokenProvider.serviceToken())
                    .body(new SecurityEventRequest(userId, eventType, ipAddress, userAgent))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            log.warn("Could not send security event {} for user {}: {}", eventType, userId, ex.getMessage());
        }
    }
}
