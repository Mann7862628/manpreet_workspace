package com.ecommerce.audit.controller;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.audit.dto.AuditEventRequest;
import com.ecommerce.audit.dto.AuditEventResponse;
import com.ecommerce.audit.service.AuditService;

@RestController
@RequestMapping("/api/v1/audit-events")
public class AuditEventController {

    private final AuditService auditService;

    public AuditEventController(AuditService auditService) {
        this.auditService = auditService;
    }

    /** Written by other services only. No Location header: entries are read by query, not by id. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SERVICE')")
    public AuditEventResponse record(@Valid @RequestBody AuditEventRequest request) {
        return auditService.record(request);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<AuditEventResponse> search(@RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId,
            @RequestParam(required = false) String userId,
            @PageableDefault(size = 50, sort = "timestamp", direction = Sort.Direction.DESC) Pageable pageable) {
        return auditService.findAuditEvents(entityType, entityId, userId, pageable);
    }
}
