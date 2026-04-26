package com.ennedibank.service;

import com.ennedibank.dto.request.LoginRequest;
import com.ennedibank.dto.request.RegisterRequest;
import com.ennedibank.dto.response.AuthResponse;
import com.ennedibank.dto.response.UserResponse;
import com.ennedibank.entity.core.User;
import com.ennedibank.exception.BadRequestException;
import com.ennedibank.exception.UnauthorizedException;
import com.ennedibank.repository.audit.LoginAttemptRepository;
import com.ennedibank.repository.core.UserRepository;
import com.ennedibank.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Service d'authentification - login, register, logout
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final LoginAttemptRepository loginAttemptRepository;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    // ─── Connexion ───────────────────────────────────────────────────────────

    @Transactional
    public AuthResponse login(LoginRequest request, String ipAddress) {
        // Vérifier si le compte existe
        User user = userRepository.findByEmailAndIsDeletedFalse(request.getEmail())
            .orElseThrow(() -> {
                auditService.logLoginAttempt(request.getEmail(), false, "Compte introuvable");
                return new UnauthorizedException("Email ou mot de passe incorrect");
            });

        // Vérifier si le compte est actif
        if (user.getStatus() == User.Status.SUSPENDED) {
            auditService.logLoginAttempt(request.getEmail(), false, "Compte bloqué");
            auditService.logSecurityEvent("LOGIN_BLOCKED_ACCOUNT",
                "Tentative de connexion sur compte bloqué : " + request.getEmail(),
                request.getEmail(),
                com.ennedibank.entity.audit.SecurityEvent.Severity.MEDIUM);
            throw new UnauthorizedException("Votre compte est bloqué. Contactez l'administrateur.");
        }

        // Authentifier avec Spring Security
        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
        } catch (BadCredentialsException e) {
            auditService.logLoginAttempt(request.getEmail(), false, "Mot de passe incorrect");
            throw new UnauthorizedException("Email ou mot de passe incorrect");
        }

        // Mettre à jour la date de dernière connexion
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        // Générer le token JWT
        String token = jwtService.generateToken(user);

        // Audit succès
        auditService.logLoginAttempt(request.getEmail(), true, null);
        auditService.logLogin(user.getId(), user.getFirstName() + " " + user.getLastName(), ipAddress);

        log.info("Connexion réussie pour : {}", request.getEmail());

        return AuthResponse.builder()
            .token(token)
            .type("Bearer")
            .userId(user.getId())
            .email(user.getEmail())
            .role(user.getRole().name())
            .expiresIn(jwtService.getExpirationTime())
            .build();
    }

    // ─── Inscription ─────────────────────────────────────────────────────────

    @Transactional
    public UserResponse register(RegisterRequest request) {
        // Vérifier si l'email est déjà utilisé
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Un compte existe déjà avec cet email : " + request.getEmail());
        }

        // Créer le nouvel utilisateur
        User user = User.builder()
            .name(buildFullName(request.getFirstName(), request.getLastName()))
            .firstName(request.getFirstName())
            .lastName(request.getLastName())
            .email(request.getEmail())
            .passwordHash(passwordEncoder.encode(request.getPassword()))
            .phone(request.getPhone())
            .address(request.getAddress())
            .birthDate(request.getBirthDate())
            .role(User.Role.USER)
            .status(User.Status.ACTIVE)
            .build();

        User savedUser = userRepository.save(user);

        // Audit de création
        auditService.logCreate(null, "SYSTEM", "users", savedUser.getId(), UserResponse.from(savedUser), "127.0.0.1");

        log.info("Nouvel utilisateur enregistré : {}", request.getEmail());

        return UserResponse.from(savedUser);
    }

    // ─── Utilisateur courant ─────────────────────────────────────────────────

    public UserResponse getCurrentUser(String email) {
        User user = userRepository.findByEmailAndIsDeletedFalse(email)
            .orElseThrow(() -> new UnauthorizedException("Session invalide"));
        return UserResponse.from(user);
    }

    private String buildFullName(String firstName, String lastName) {
        String first = firstName == null ? "" : firstName.trim();
        String last = lastName == null ? "" : lastName.trim();
        return (first + " " + last).trim();
    }
}
