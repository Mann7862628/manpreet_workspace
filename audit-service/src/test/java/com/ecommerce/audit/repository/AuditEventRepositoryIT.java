package com.ecommerce.audit.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

import com.ecommerce.audit.document.AuditEvent;

/** Needs Docker; runs with `mvn verify`. */
@DataMongoTest
@Testcontainers
class AuditEventRepositoryIT {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

    @Autowired private AuditEventRepository repository;

    @Test
    void shouldFindEventsForEntity() {
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        repository.save(new AuditEvent(null, "order-service", "ORDER_PLACED", "Order", "100", "7", now, Map.of()));
        repository.save(new AuditEvent(null, "order-service", "ORDER_PLACED", "Order", "101", "7", now, Map.of()));

        var page = repository.findByEntityTypeAndEntityId("Order", "100", PageRequest.of(0, 10));

        assertThat(page.getContent()).singleElement().extracting(AuditEvent::entityId).isEqualTo("100");
    }
}
