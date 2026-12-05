package com.ecommerce.audit.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import com.ecommerce.audit.document.SecurityEvent;

/** Deliberately has no update or delete methods: the log is append-only. */
public interface SecurityEventRepository extends Repository<SecurityEvent, String> {

    SecurityEvent save(SecurityEvent event);

    Page<SecurityEvent> findByUserId(String userId, Pageable pageable);
}
