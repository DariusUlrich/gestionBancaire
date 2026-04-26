package com.ennedibank.service;

import com.ennedibank.dto.request.ChangePasswordRequest;
import com.ennedibank.dto.request.RegisterRequest;
import com.ennedibank.dto.request.UpdateProfileRequest;
import com.ennedibank.dto.response.PageResponse;
import com.ennedibank.dto.response.UserResponse;
import com.ennedibank.entity.core.User;
import com.ennedibank.exception.BadRequestException;
import com.ennedibank.exception.ResourceNotFoundException;
import com.ennedibank.repository.core.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Service de gestion des utilisateurs
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    // ─── Liste paginée ───────────────────────────────────────────────────────

    public PageResponse<UserResponse> getAllUsers(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<User> users = userRepository.findAllNonDeletedUsers(search, pageable);
        Page<UserResponse> mapped = users.map(UserResponse::from);
        return PageResponse.from(mapped);
    }

    // ─── Récupération par ID ─────────────────────────────────────────────────

    public UserResponse getUserById(Long id) {
        User user = findActiveUserById(id);
        return UserResponse.from(user);
    }

    // ─── Profil de l'utilisateur connecté ───────────────────────────────────

    public UserResponse getProfile(String email) {
        User user = userRepository.findByEmailAndIsDeletedFalse(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        return UserResponse.from(user);
    }

    // ─── Création (admin) ────────────────────────────────────────────────────

    @Transactional
    public UserResponse createUser(RegisterRequest request, String adminEmail) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email déjà utilisé : " + request.getEmail());
        }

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

        User saved = userRepository.save(user);

        User admin = userRepository.findByEmailAndIsDeletedFalse(adminEmail).orElse(null);
        auditService.logCreate(
            admin != null ? admin.getId() : null,
            adminEmail, "users", saved.getId(), UserResponse.from(saved), "127.0.0.1"
        );

        return UserResponse.from(saved);
    }

    // ─── Mise à jour du profil ───────────────────────────────────────────────

    @Transactional
    public UserResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmailAndIsDeletedFalse(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));

        UserResponse oldData = UserResponse.from(user);

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAddress() != null) user.setAddress(request.getAddress());
        if (request.getBirthDate() != null) user.setBirthDate(request.getBirthDate());
        syncLegacyName(user);

        User saved = userRepository.save(user);
        auditService.logUpdate(saved.getId(), email, "users", saved.getId(),
            oldData, UserResponse.from(saved), "127.0.0.1");

        return UserResponse.from(saved);
    }

    // ─── Mise à jour par admin ───────────────────────────────────────────────

    @Transactional
    public UserResponse updateUser(Long id, UpdateProfileRequest request, String adminEmail) {
        User user = findActiveUserById(id);
        UserResponse oldData = UserResponse.from(user);

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAddress() != null) user.setAddress(request.getAddress());
        if (request.getBirthDate() != null) user.setBirthDate(request.getBirthDate());
        syncLegacyName(user);

        User saved = userRepository.save(user);

        User admin = userRepository.findByEmailAndIsDeletedFalse(adminEmail).orElse(null);
        auditService.logUpdate(
            admin != null ? admin.getId() : null, adminEmail,
            "users", saved.getId(), oldData, UserResponse.from(saved), "127.0.0.1"
        );

        return UserResponse.from(saved);
    }

    // ─── Changement de mot de passe ──────────────────────────────────────────

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = userRepository.findByEmailAndIsDeletedFalse(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));

        // Vérifier l'ancien mot de passe
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Mot de passe actuel incorrect");
        }

        // Vérifier la confirmation
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Les nouveaux mots de passe ne correspondent pas");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        auditService.logUpdate(user.getId(), email, "users", user.getId(),
            "password_changed", null, "127.0.0.1");

        log.info("Mot de passe changé pour : {}", email);
    }

    // ─── Bloquer un utilisateur ──────────────────────────────────────────────

    @Transactional
    public UserResponse blockUser(Long id, String adminEmail) {
        User user = findActiveUserById(id);
        UserResponse oldData = UserResponse.from(user);

        user.setStatus(User.Status.SUSPENDED);
        User saved = userRepository.save(user);

        User admin = userRepository.findByEmailAndIsDeletedFalse(adminEmail).orElse(null);
        auditService.logUpdate(
            admin != null ? admin.getId() : null, adminEmail,
            "users", id, oldData, UserResponse.from(saved), "127.0.0.1"
        );
        auditService.logSecurityEvent("USER_BLOCKED",
            "Utilisateur bloqué par admin : " + user.getEmail(),
            user.getEmail(),
            com.ennedibank.entity.audit.SecurityEvent.Severity.MEDIUM);

        return UserResponse.from(saved);
    }

    // ─── Activer un utilisateur ──────────────────────────────────────────────

    @Transactional
    public UserResponse activateUser(Long id, String adminEmail) {
        User user = userRepository.findById(id)
            .filter(u -> !u.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable avec l'id : " + id));

        user.setStatus(User.Status.ACTIVE);
        User saved = userRepository.save(user);

        User admin = userRepository.findByEmailAndIsDeletedFalse(adminEmail).orElse(null);
        auditService.logUpdate(
            admin != null ? admin.getId() : null, adminEmail,
            "users", id, "SUSPENDED", "ACTIVE", "127.0.0.1"
        );

        return UserResponse.from(saved);
    }

    // ─── Suppression logique (soft delete) ───────────────────────────────────

    @Transactional
    public void deleteUser(Long id, String adminEmail) {
        User user = findActiveUserById(id);
        UserResponse deletedData = UserResponse.from(user);

        // Soft delete - jamais de suppression physique
        user.setDeleted(true);
        user.setStatus(User.Status.DELETED);
        userRepository.save(user);

        User admin = userRepository.findByEmailAndIsDeletedFalse(adminEmail).orElse(null);
        auditService.logDelete(
            admin != null ? admin.getId() : null, adminEmail,
            "users", id, deletedData, "127.0.0.1"
        );

        log.info("Utilisateur soft-deleted : {}", id);
    }

    // ─── Upload avatar ───────────────────────────────────────────────────────

    @Transactional
    public String uploadAvatar(String email, MultipartFile file) {
        User user = userRepository.findByEmailAndIsDeletedFalse(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));

        // Vérification type de fichier
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BadRequestException("Seules les images sont autorisées");
        }

        try {
            // Créer le dossier uploads si nécessaire
            Path uploadDir = Paths.get("./uploads/avatars");
            Files.createDirectories(uploadDir);

            // Générer un nom de fichier unique
            String extension = getExtension(file.getOriginalFilename());
            String fileName = "avatar_" + user.getId() + "_" + UUID.randomUUID() + extension;
            Path filePath = uploadDir.resolve(fileName);

            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            String avatarUrl = "/uploads/avatars/" + fileName;
            user.setAvatar(avatarUrl);
            userRepository.save(user);

            log.info("Avatar uploadé pour l'utilisateur : {}", email);
            return avatarUrl;

        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de l'upload de l'avatar : " + e.getMessage());
        }
    }

    // ─── Utilitaires privés ──────────────────────────────────────────────────

    private User findActiveUserById(Long id) {
        return userRepository.findById(id)
            .filter(u -> !u.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable avec l'id : " + id));
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return ".jpg";
        return filename.substring(filename.lastIndexOf("."));
    }

    private void syncLegacyName(User user) {
        user.setName(buildFullName(user.getFirstName(), user.getLastName()));
    }

    private String buildFullName(String firstName, String lastName) {
        String first = firstName == null ? "" : firstName.trim();
        String last = lastName == null ? "" : lastName.trim();
        return (first + " " + last).trim();
    }
}
