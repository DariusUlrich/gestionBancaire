package com.ennedibank.controller;

import com.ennedibank.dto.response.ApiResponse;
import com.ennedibank.dto.response.AuditLogResponse;
import com.ennedibank.dto.response.PageResponse;
import com.ennedibank.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Contrôleur des logs d'audit - /api/audit-logs
 * Accès réservé aux administrateurs uniquement
 */
@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
@Tag(name = "Audit Logs", description = "Traçabilité complète des actions (réservé admin)")
public class AuditLogController {

    private final AuditLogService auditLogService;

    // GET /api/audit-logs?page=0&size=20&severity=HIGH&action=LOGIN&search=admin
    @GetMapping
    @Operation(summary = "Lister les logs d'audit avec filtres (admin)")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> getAuditLogs(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(required = false) String severity,
        @RequestParam(required = false) String action,
        @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(ApiResponse.success("Logs d'audit récupérés",
            auditLogService.getAuditLogs(page, size, severity, action, search)));
    }
}
