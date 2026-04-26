package com.ennedibank.controller;

import com.ennedibank.dto.request.LoginRequest;
import com.ennedibank.dto.request.RegisterRequest;
import com.ennedibank.dto.response.ApiResponse;
import com.ennedibank.dto.response.AuthResponse;
import com.ennedibank.dto.response.UserResponse;
import com.ennedibank.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

/**
 * Contrôleur d'authentification - /api/auth
 */

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification", description = "Login, inscription et informations du compte connecté")
public class AuthController {

    private final AuthService authService;

    // POST /api/auth/login
    @PostMapping("/login")
    @Operation(summary = "Connexion utilisateur", description = "Retourne un token JWT valide 24h")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String ipAddress = com.ennedibank.service.AuditService.extractIpAddressFromRequest(httpRequest);
        AuthResponse authResponse = authService.login(request, ipAddress);
        return ResponseEntity.ok(ApiResponse.success("Connexion réussie", authResponse));
    }

    // POST /api/auth/register
    @PostMapping("/register")
    @Operation(summary = "Inscription d'un nouvel utilisateur")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Compte créé avec succès", user));
    }

    // POST /api/auth/logout
    @PostMapping("/logout")
    @Operation(summary = "Déconnexion (côté client - invalider le token localement)")
    public ResponseEntity<ApiResponse<Void>> logout() {
        // JWT est stateless : la déconnexion se fait en supprimant le token côté client
        return ResponseEntity.ok(ApiResponse.success("Déconnexion réussie", null));
    }

    // GET /api/auth/me
    @GetMapping("/me")
    @Operation(summary = "Retourne le profil de l'utilisateur connecté")
    public ResponseEntity<ApiResponse<UserResponse>> me(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        UserResponse user = authService.getCurrentUser(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Profil récupéré", user));
    }
}
