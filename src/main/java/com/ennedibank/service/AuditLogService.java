package com.ennedibank.service;

import com.ennedibank.dto.response.AuditLogResponse;
import com.ennedibank.dto.response.PageResponse;
import com.ennedibank.entity.audit.AuditLog;
import com.ennedibank.repository.audit.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/**
 * Service de récupération des logs d'audit
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public PageResponse<AuditLogResponse> getAuditLogs(
        int page, int size, String severity, String action, String search
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        AuditLog.Severity sev = null;
        if (severity != null && !severity.isBlank()) {
            try { sev = AuditLog.Severity.valueOf(severity.toUpperCase()); }
            catch (IllegalArgumentException ignored) {}
        }

        Page<AuditLog> logs = auditLogRepository.findAllWithFilters(sev, action, search, pageable);
        Page<AuditLogResponse> mapped = logs.map(AuditLogResponse::from);
        return PageResponse.from(mapped);
    }
}
