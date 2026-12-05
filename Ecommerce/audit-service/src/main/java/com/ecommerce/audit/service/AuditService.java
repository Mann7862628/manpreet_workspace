package com.ecommerce.audit.service;

import java.time.Clock;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.ecommerce.audit.document.AuditEvent;
import com.ecommerce.audit.document.SecurityEvent;
import com.ecommerce.audit.dto.AuditEventRequest;
import com.ecommerce.audit.dto.AuditEventResponse;
import com.ecommerce.audit.dto.SecurityEventRequest;
import com.ecommerce.audit.dto.SecurityEventResponse;
import com.ecommerce.audit.exception.BadRequestException;
import com.ecommerce.audit.mapper.AuditMapper;
import com.ecommerce.audit.repository.AuditEventRepository;
import com.ecommerce.audit.repository.SecurityEventRepository;

/** Records events with a server-side timestamp; callers cannot back-date entries. */
@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;
    private final SecurityEventRepository securityEventRepository;
    private final Clock clock;

    public AuditService(AuditEventRepository auditEventRepository, SecurityEventRepository securityEventRepository,
            Clock clock) {
        this.auditEventRepository = auditEventRepository;
        this.securityEventRepository = securityEventRepository;
        this.clock = clock;
    }

    public AuditEventResponse record(AuditEventRequest request) {
        AuditEvent event = new AuditEvent(null, request.service(), request.action(), request.entityType(),
                request.entityId(), request.userId(), clock.instant(),
                request.details() == null ? Map.of() : request.details());
        return AuditMapper.toResponse(auditEventRepository.save(event));
    }

    public SecurityEventResponse record(SecurityEventRequest request) {
        SecurityEvent event = new SecurityEvent(null, request.userId(), request.eventType(), request.ipAddress(),
                request.userAgent(), clock.instant());
        return AuditMapper.toResponse(securityEventRepository.save(event));
    }

    public Page<AuditEventResponse> findAuditEvents(String entityType, String entityId, String userId, Pageable pageable) {
        Page<AuditEvent> page;
        if (entityType != null && entityId != null) {
            page = auditEventRepository.findByEntityTypeAndEntityId(entityType, entityId, pageable);
        } else if (entityType != null || entityId != null) {
            throw new BadRequestException("entityType and entityId must be given together");
        } else if (userId != null) {
            page = auditEventRepository.findByUserId(userId, pageable);
        } else {
            page = auditEventRepository.findAll(pageable);
        }
        return page.map(AuditMapper::toResponse);
    }

    public Page<SecurityEventResponse> findSecurityEvents(String userId, Pageable pageable) {
        return securityEventRepository.findByUserId(userId, pageable).map(AuditMapper::toResponse);
    }
}
