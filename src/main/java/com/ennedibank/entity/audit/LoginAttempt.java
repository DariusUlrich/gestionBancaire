package com.ennedibank.entity.audit;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Tentatives de connexion enregistrées dans audit_db
 */
@Entity
@Table(name = "login_attempts", indexes = {
    @Index(name = "idx_login_email", columnList = "email"),
    @Index(name = "idx_login_ip", columnList = "ipAddress"),
    @Index(name = "idx_login_date", columnList = "attemptDate")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(length = 50)
    private String ipAddress;

    @Column(length = 500)
    private String userAgent;

    @Column(nullable = false)
    private boolean success;

    @Column(length = 200)
    private String failureReason;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime attemptDate;
}
