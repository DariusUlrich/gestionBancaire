package com.ennedibank.service;

import com.ennedibank.entity.audit.AuditLog;
import com.ennedibank.entity.audit.LoginAttempt;
import com.ennedibank.entity.audit.SecurityEvent;
import com.ennedibank.repository.audit.AuditLogRepository;
import com.ennedibank.repository.audit.LoginAttemptRepository;
import com.ennedibank.repository.audit.SecurityEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Service central d'audit - enregistre TOUTES les actions dans audit_db
 * Méthodes asynchrones pour ne pas bloquer les appels principaux
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final LoginAttemptRepository loginAttemptRepository;
    private final SecurityEventRepository securityEventRepository;
    private final ObjectMapper objectMapper;

    // ─── Log générique ───────────────────────────────────────────────────────

    @Async
    @Transactional("auditTransactionManager")
    public void log(Long userId, String userName, String action, String tableName,
                    Long recordId, Object oldData, Object newData,
                    AuditLog.Severity severity, String status, String ipAddress) {
        try {
            AuditLog auditLog = AuditLog.builder()
                .userId(userId)
                .userName(userName)
                .action(action)
                .tableName(tableName)
                .recordId(recordId)
                .oldData(toJson(oldData))
                .newData(toJson(newData))
                .ipAddress(ipAddress != null ? ipAddress : extractIpAddress())
                .userAgent(extractUserAgent())
                .severity(severity)
                .status(status)
                .build();
            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Erreur lors de l'enregistrement de l'audit : {}", e.getMessage());
        }
    }

    // ─── Raccourcis sémantiques ──────────────────────────────────────────────

    @Async
    public void logCreate(Long userId, String userName, String tableName, Long recordId, Object newData, String ipAddress) {
        log(userId, userName, "CREATE", tableName, recordId, null, newData, AuditLog.Severity.LOW, "SUCCESS", ipAddress);
    }

    @Async
    public void logUpdate(Long userId, String userName, String tableName, Long recordId,
                          Object oldData, Object newData, String ipAddress) {
        log(userId, userName, "UPDATE", tableName, recordId, oldData, newData, AuditLog.Severity.LOW, "SUCCESS", ipAddress);
    }

    @Async
    public void logDelete(Long userId, String userName, String tableName, Long recordId, Object deletedData, String ipAddress) {
        log(userId, userName, "DELETE", tableName, recordId, deletedData, null, AuditLog.Severity.MEDIUM, "SUCCESS", ipAddress);
    }

    @Async
    public void logTransaction(Long userId, String userName, Long transactionId,
                               String action, Object data, String ipAddress) {
        log(userId, userName, "TRANSACTION_" + action, "transactions", transactionId,
            null, data, AuditLog.Severity.HIGH, "SUCCESS", ipAddress);
    }

    @Async
    public void logLogin(Long userId, String userName, String ipAddress) {
        log(userId, userName, "LOGIN", "users", userId, null, null, AuditLog.Severity.LOW, "SUCCESS", ipAddress);
    }

    @Async
    public void logLogout(Long userId, String userName, String ipAddress) {
        log(userId, userName, "LOGOUT", "users", userId, null, null, AuditLog.Severity.LOW, "SUCCESS", ipAddress);
    }

    @Async
    public void logError(Long userId, String userName, String action, String tableName,
                         Long recordId, String errorMessage, String ipAddress) {
        log(userId, userName, action + "_ERROR", tableName, recordId, null,
            errorMessage, AuditLog.Severity.HIGH, "FAILED", ipAddress);
    }

    // ─── Tentatives de connexion ─────────────────────────────────────────────

    @Async
    @Transactional("auditTransactionManager")
    public void logLoginAttempt(String email, boolean success, String failureReason) {
        try {
            LoginAttempt attempt = LoginAttempt.builder()
                .email(email)
                .ipAddress(extractIpAddress())
                .userAgent(extractUserAgent())
                .success(success)
                .failureReason(failureReason)
                .build();
            loginAttemptRepository.save(attempt);
        } catch (Exception e) {
            log.error("Erreur lors de l'enregistrement de la tentative de connexion : {}", e.getMessage());
        }
    }

    // ─── Événements de sécurité ──────────────────────────────────────────────

    @Async
    @Transactional("auditTransactionManager")
    public void logSecurityEvent(String eventType, String description,
                                 String targetUser, SecurityEvent.Severity severity) {
        try {
            SecurityEvent event = SecurityEvent.builder()
                .eventType(eventType)
                .description(description)
                .ipAddress(extractIpAddress())
                .targetUser(targetUser)
                .severity(severity)
                .userAgent(extractUserAgent())
                .build();
            securityEventRepository.save(event);
        } catch (Exception e) {
            log.error("Erreur lors de l'enregistrement de l'événement de sécurité : {}", e.getMessage());
        }
    }

    // ─── Utilitaires publics ──────────────────────────────────────────────────

    public static String extractIpAddressFromRequest(HttpServletRequest request) {
        if (request == null) return "UNKNOWN";
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isEmpty()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    // ─── Utilitaires privés ──────────────────────────────────────────────────

    private String toJson(Object obj) {
        if (obj == null) return null;
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            return obj.toString();
        }
    }

    private String extractIpAddress() {
        try {
            ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                String forwardedFor = request.getHeader("X-Forwarded-For");
                if (forwardedFor != null && !forwardedFor.isEmpty()) {
                    return forwardedFor.split(",")[0].trim();
                }
                return request.getRemoteAddr();
            }
        } catch (Exception e) {
            log.debug("Impossible d'extraire l'IP : {}", e.getMessage());
        }
        return "UNKNOWN";
    }

    private String extractUserAgent() {
        try {
            ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                return attrs.getRequest().getHeader("User-Agent");
            }
        } catch (Exception e) {
            log.debug("Impossible d'extraire le User-Agent : {}", e.getMessage());
        }
        return "UNKNOWN";
    }
}
