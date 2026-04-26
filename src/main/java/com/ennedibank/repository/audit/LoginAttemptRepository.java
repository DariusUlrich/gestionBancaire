package com.ennedibank.repository.audit;

import com.ennedibank.entity.audit.LoginAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

/**
 * Repository pour les tentatives de connexion - base audit_db
 */
@Repository
public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

    @Query("SELECT COUNT(l) FROM LoginAttempt l WHERE l.email = :email " +
           "AND l.success = false AND l.attemptDate >= :since")
    long countFailedAttemptsSince(@Param("email") String email, @Param("since") LocalDateTime since);
}
