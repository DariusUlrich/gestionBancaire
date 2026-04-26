package com.ennedibank.repository.audit;

import com.ennedibank.entity.audit.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repository pour les logs d'audit - base audit_db
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:severity IS NULL OR a.severity = :severity) AND " +
           "(COALESCE(:action, '') = '' OR LOWER(a.action) LIKE LOWER(CONCAT('%', :action, '%'))) AND " +
           "(COALESCE(:search, '') = '' OR LOWER(a.userName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(a.tableName) LIKE LOWER(CONCAT('%', :search, '%')))" +
           "ORDER BY a.createdAt DESC")
    Page<AuditLog> findAllWithFilters(
        @Param("severity") AuditLog.Severity severity,
        @Param("action") String action,
        @Param("search") String search,
        Pageable pageable
    );
}
