package com.ennedibank.controller;

import com.ennedibank.dto.request.CreateAccountRequestSubmission;
import com.ennedibank.dto.request.RejectAccountRequestRequest;
import com.ennedibank.dto.response.AccountRequestResponse;
import com.ennedibank.dto.response.ApiResponse;
import com.ennedibank.service.AccountRequestService;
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

import java.util.List;

@RestController
@RequestMapping("/api/account-requests")
@RequiredArgsConstructor
@Tag(name = "Demandes de compte", description = "Demande d'ouverture de compte et validation admin")
public class AccountRequestController {

    private final AccountRequestService accountRequestService;

    @PostMapping
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Créer une demande d'ouverture de compte")
    public ResponseEntity<ApiResponse<AccountRequestResponse>> createRequest(
        @Valid @RequestBody CreateAccountRequestSubmission request,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        AccountRequestResponse response = accountRequestService.submitRequest(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Demande de compte créée avec succès", response));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Lister mes demandes de compte")
    public ResponseEntity<ApiResponse<List<AccountRequestResponse>>> getMyRequests(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Mes demandes récupérées",
            accountRequestService.getMyRequests(userDetails.getUsername())));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Lister les demandes de compte en attente")
    public ResponseEntity<ApiResponse<List<AccountRequestResponse>>> getPendingRequests() {
        return ResponseEntity.ok(ApiResponse.success("Demandes en attente récupérées",
            accountRequestService.getPendingRequests()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Lister les demandes de compte avec filtre de statut optionnel")
    public ResponseEntity<ApiResponse<List<AccountRequestResponse>>> getRequests(
        @RequestParam(required = false) String status
    ) {
        return ResponseEntity.ok(ApiResponse.success("Demandes récupérées",
            accountRequestService.getRequestsByStatus(status)));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Valider une demande de compte")
    public ResponseEntity<ApiResponse<AccountRequestResponse>> approve(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        AccountRequestResponse response = accountRequestService.approve(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Demande validée, compte créé", response));
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Refuser une demande de compte")
    public ResponseEntity<ApiResponse<AccountRequestResponse>> reject(
        @PathVariable Long id,
        @Valid @RequestBody RejectAccountRequestRequest request,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        AccountRequestResponse response = accountRequestService.reject(id, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Demande refusée", response));
    }
}
