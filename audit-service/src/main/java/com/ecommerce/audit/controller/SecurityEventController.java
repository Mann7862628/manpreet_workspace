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

import com.ecommerce.audit.dto.SecurityEventRequest;
import com.ecommerce.audit.dto.SecurityEventResponse;
import com.ecommerce.audit.service.AuditService;

@RestController
@RequestMapping("/api/v1/security-events")
public class SecurityEventController {

    private final AuditService auditService;

    public SecurityEventController(AuditService auditService) {
        this.auditService = auditService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SERVICE')")
    public SecurityEventResponse record(@Valid @RequestBody SecurityEventRequest request) {
        return auditService.record(request);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<SecurityEventResponse> byUser(@RequestParam String userId,
            @PageableDefault(size = 50, sort = "timestamp", direction = Sort.Direction.DESC) Pageable pageable) {
        return auditService.findSecurityEvents(userId, pageable);
    }
}
