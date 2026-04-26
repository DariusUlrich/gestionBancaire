package com.ennedibank.controller;

import com.ennedibank.dto.request.CreateAccountRequest;
import com.ennedibank.dto.response.AccountResponse;
import com.ennedibank.dto.response.ApiResponse;
import com.ennedibank.dto.response.PageResponse;
import com.ennedibank.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Contrôleur des comptes bancaires - /api/accounts
 */
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@Tag(name = "Comptes Bancaires", description = "Gestion des comptes bancaires")
public class AccountController {

    private final AccountService accountService;

    // GET /api/accounts?page=0&size=10&search=
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Lister tous les comptes (admin, paginé)")
    public ResponseEntity<ApiResponse<PageResponse<AccountResponse>>> getAllAccounts(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(ApiResponse.success("Comptes récupérés",
            accountService.getAllAccounts(page, size, search)));
    }

    // GET /api/accounts/my
    @GetMapping("/my")
    @Operation(summary = "Comptes de l'utilisateur connecté")
    public ResponseEntity<ApiResponse<List<AccountResponse>>> getMyAccounts(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Mes comptes récupérés",
            accountService.getUserAccounts(userDetails.getUsername())));
    }

    // GET /api/accounts/{id}
    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un compte par ID")
    public ResponseEntity<ApiResponse<AccountResponse>> getAccountById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Compte récupéré",
            accountService.getAccountById(id)));
    }

    // GET /api/accounts/{id}/balance
    @GetMapping("/{id}/balance")
    @Operation(summary = "Consulter le solde d'un compte")
    public ResponseEntity<ApiResponse<Map<String, BigDecimal>>> getBalance(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Solde récupéré",
            accountService.getAccountBalance(id)));
    }

    // POST /api/accounts
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Créer un compte bancaire (admin)")
    public ResponseEntity<ApiResponse<AccountResponse>> createAccount(
        @Valid @RequestBody CreateAccountRequest request,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        AccountResponse account = accountService.createAccount(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Compte créé avec succès", account));
    }

    // PUT /api/accounts/{id}/suspend
    @PutMapping("/{id}/suspend")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Suspendre un compte")
    public ResponseEntity<ApiResponse<AccountResponse>> suspendAccount(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Compte suspendu",
            accountService.suspendAccount(id, userDetails.getUsername())));
    }

    // PUT /api/accounts/{id}/activate
    @PutMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Réactiver un compte")
    public ResponseEntity<ApiResponse<AccountResponse>> activateAccount(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Compte réactivé",
            accountService.activateAccount(id, userDetails.getUsername())));
    }

    // DELETE /api/accounts/{id}
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Supprimer un compte (soft delete, solde doit être nul)")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        accountService.deleteAccount(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Compte supprimé", null));
    }
}
