package com.ennedibank.dto.response;

import com.ennedibank.entity.audit.AuditLog;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO de réponse pour les logs d'audit
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {

    private Long id;
    private Long userId;
    private String userName;
    private String action;
    private String tableName;
    private Long recordId;
    private String oldData;
    private String newData;
    private String ipAddress;
    private String userAgent;
    private String severity;
    private String status;
    private LocalDateTime createdAt;

    public static AuditLogResponse from(AuditLog log) {
        return AuditLogResponse.builder()
            .id(log.getId())
            .userId(log.getUserId())
            .userName(log.getUserName())
            .action(log.getAction())
            .tableName(log.getTableName())
            .recordId(log.getRecordId())
            .oldData(log.getOldData())
            .newData(log.getNewData())
            .ipAddress(log.getIpAddress())
            .userAgent(log.getUserAgent())
            .severity(log.getSeverity().name())
            .status(log.getStatus())
            .createdAt(log.getCreatedAt())
            .build();
    }
}
