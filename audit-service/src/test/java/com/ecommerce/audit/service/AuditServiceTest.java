package com.ecommerce.audit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import com.ecommerce.audit.document.AuditEvent;
import com.ecommerce.audit.dto.AuditEventRequest;
import com.ecommerce.audit.exception.BadRequestException;
import com.ecommerce.audit.repository.AuditEventRepository;
import com.ecommerce.audit.repository.SecurityEventRepository;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock private AuditEventRepository auditEventRepository;
    @Mock private SecurityEventRepository securityEventRepository;

    private AuditService auditService;

    @BeforeEach
    void setUp() {
        auditService = new AuditService(auditEventRepository, securityEventRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldStampEventWithServerTimeAndDefaultEmptyDetails() {
        when(auditEventRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        auditService.record(new AuditEventRequest("order-service", "ORDER_PLACED", "Order", "100", "7", null));

        ArgumentCaptor<AuditEvent> saved = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditEventRepository).save(saved.capture());
        assertThat(saved.getValue().timestamp()).isEqualTo(NOW);
        assertThat(saved.getValue().details()).isEqualTo(Map.of());
    }

    @Test
    void shouldSearchByEntity() {
        var pageable = PageRequest.of(0, 10);
        when(auditEventRepository.findByEntityTypeAndEntityId("Order", "100", pageable)).thenReturn(Page.empty());

        assertThat(auditService.findAuditEvents("Order", "100", null, pageable)).isEmpty();
    }

    @Test
    void shouldRequireEntityTypeAndIdTogether() {
        assertThatThrownBy(() -> auditService.findAuditEvents("Order", null, null, PageRequest.of(0, 10)))
                .isInstanceOf(BadRequestException.class);
    }
}
