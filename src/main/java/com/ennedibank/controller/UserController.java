package com.ennedibank.controller;

import com.ennedibank.dto.request.ChangePasswordRequest;
import com.ennedibank.dto.request.RegisterRequest;
import com.ennedibank.dto.request.UpdateProfileRequest;
import com.ennedibank.dto.response.ApiResponse;
import com.ennedibank.dto.response.PageResponse;
import com.ennedibank.dto.response.UserResponse;
import com.ennedibank.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * Contrôleur de gestion des utilisateurs - /api/users
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Utilisateurs", description = "CRUD et gestion des utilisateurs")
public class UserController {

    private final UserService userService;

    // ─── Routes ADMIN ────────────────────────────────────────────────────────

    // GET /api/users?page=0&size=10&search=
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Lister tous les utilisateurs (paginé)")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> getAllUsers(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(ApiResponse.success("Utilisateurs récupérés",
            userService.getAllUsers(page, size, search)));
    }

    // GET /api/users/{id}
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Récupérer un utilisateur par ID")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Utilisateur récupéré", userService.getUserById(id)));
    }

    // POST /api/users
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Créer un utilisateur (admin)")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
        @Valid @RequestBody RegisterRequest request,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        UserResponse user = userService.createUser(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Utilisateur créé", user));
    }

    // PUT /api/users/{id}
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Modifier un utilisateur (admin)")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
        @PathVariable Long id,
        @RequestBody UpdateProfileRequest request,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Utilisateur modifié",
            userService.updateUser(id, request, userDetails.getUsername())));
    }

    // PUT /api/users/{id}/block
    @PutMapping("/{id}/block")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Bloquer un utilisateur")
    public ResponseEntity<ApiResponse<UserResponse>> blockUser(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Utilisateur bloqué",
            userService.blockUser(id, userDetails.getUsername())));
    }

    // PUT /api/users/{id}/activate
    @PutMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Activer un utilisateur")
    public ResponseEntity<ApiResponse<UserResponse>> activateUser(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Utilisateur activé",
            userService.activateUser(id, userDetails.getUsername())));
    }

    // DELETE /api/users/{id}
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Supprimer un utilisateur (soft delete)")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        userService.deleteUser(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Utilisateur supprimé", null));
    }

    // ─── Routes CLIENT ───────────────────────────────────────────────────────

    // GET /api/users/profile
    @GetMapping("/profile")
    @Operation(summary = "Récupérer le profil de l'utilisateur connecté")
    public ResponseEntity<ApiResponse<UserResponse>> getProfile(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Profil récupéré",
            userService.getProfile(userDetails.getUsername())));
    }

    // PUT /api/users/profile
    @PutMapping("/profile")
    @Operation(summary = "Modifier le profil de l'utilisateur connecté")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(
        @RequestBody UpdateProfileRequest request,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Profil mis à jour",
            userService.updateProfile(userDetails.getUsername(), request)));
    }

    // PUT /api/users/password
    @PutMapping("/password")
    @Operation(summary = "Changer le mot de passe")
    public ResponseEntity<ApiResponse<Void>> changePassword(
        @Valid @RequestBody ChangePasswordRequest request,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        userService.changePassword(userDetails.getUsername(), request);
        return ResponseEntity.ok(ApiResponse.success("Mot de passe modifié avec succès", null));
    }

    // POST /api/users/avatar
    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload d'un avatar")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadAvatar(
        @RequestParam("file") MultipartFile file,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        String avatarUrl = userService.uploadAvatar(userDetails.getUsername(), file);
        return ResponseEntity.ok(ApiResponse.success("Avatar uploadé", Map.of("avatarUrl", avatarUrl)));
    }
}
