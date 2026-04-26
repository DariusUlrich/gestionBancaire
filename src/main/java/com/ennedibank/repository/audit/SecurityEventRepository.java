package com.ennedibank.repository.audit;

import com.ennedibank.entity.audit.SecurityEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository pour les événements de sécurité - base audit_db
 */
@Repository
public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {
}
