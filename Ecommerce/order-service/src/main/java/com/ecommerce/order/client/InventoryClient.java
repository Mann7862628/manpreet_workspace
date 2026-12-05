package com.ecommerce.order.client;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.ecommerce.order.config.ServiceTokenProvider;
import com.ecommerce.order.config.ServicesProperties;
import com.ecommerce.order.dto.ProductSummary;
import com.ecommerce.order.dto.ReservationRequest;
import com.ecommerce.order.dto.ReservationResponse;
import com.ecommerce.order.exception.ApiException;
import com.ecommerce.order.exception.BadRequestException;
import com.ecommerce.order.exception.ConflictException;
import com.ecommerce.order.exception.NotFoundException;

/** Calls inventory-service. Its 4xx errors are translated into this service's exceptions. */
@Component
public class InventoryClient {

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokenProvider;

    public InventoryClient(RestClient.Builder builder, ServicesProperties services,
            ServiceTokenProvider serviceTokenProvider) {
        this.restClient = builder.baseUrl(services.inventoryUrl()).build();
        this.serviceTokenProvider = serviceTokenProvider;
    }

    public ProductSummary getProduct(Long productId) {
        try {
            return restClient.get()
                    .uri("/api/v1/products/{id}", productId)
                    .retrieve()
                    .body(ProductSummary.class);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new NotFoundException("Product", productId);
        } catch (RestClientException ex) {
            throw unavailable(ex);
        }
    }

    public ReservationResponse reserve(Long orderId, List<ReservationRequest.Item> items) {
        try {
            return restClient.post()
                    .uri("/api/v1/stock/reservations")
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .body(new ReservationRequest(orderId, items))
                    .retrieve()
                    .body(ReservationResponse.class);
        } catch (HttpClientErrorException.Conflict ex) {
            throw new ConflictException(detail(ex, "Insufficient stock"));
        } catch (HttpClientErrorException.NotFound | HttpClientErrorException.BadRequest ex) {
            throw new BadRequestException(detail(ex, "Cart contains an unavailable product"));
        } catch (RestClientException ex) {
            throw unavailable(ex);
        }
    }

    public void release(Long orderId) {
        try {
            restClient.post()
                    .uri("/api/v1/stock/reservations/{orderId}/release", orderId)
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw unavailable(ex);
        }
    }

    private String bearer() {
        return "Bearer " + serviceTokenProvider.serviceToken();
    }

    private static String detail(HttpClientErrorException ex, String fallback) {
        ProblemDetail problem = ex.getResponseBodyAs(ProblemDetail.class);
        return problem != null && problem.getDetail() != null ? problem.getDetail() : fallback;
    }

    private static ApiException unavailable(RestClientException ex) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Service unavailable",
                "Inventory service is unavailable: " + ex.getMessage());
    }
}
