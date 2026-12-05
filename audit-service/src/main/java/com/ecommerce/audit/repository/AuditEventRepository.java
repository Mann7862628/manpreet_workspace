package com.ecommerce.audit.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import com.ecommerce.audit.document.AuditEvent;

/** Deliberately has no update or delete methods: the audit log is append-only. */
public interface AuditEventRepository extends Repository<AuditEvent, String> {

    AuditEvent save(AuditEvent event);

    Page<AuditEvent> findByEntityTypeAndEntityId(String entityType, String entityId, Pageable pageable);

    Page<AuditEvent> findByUserId(String userId, Pageable pageable);

    Page<AuditEvent> findAll(Pageable pageable);
}
