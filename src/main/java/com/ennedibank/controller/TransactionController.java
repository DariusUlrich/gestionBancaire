package com.ennedibank.controller;

import com.ennedibank.dto.request.TransferRequest;
import com.ennedibank.dto.response.ApiResponse;
import com.ennedibank.dto.response.PageResponse;
import com.ennedibank.dto.response.TransactionResponse;
import com.ennedibank.service.ExportService;
import com.ennedibank.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrôleur des transactions financières - /api/transactions
 */
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Virements, historique et exports")
public class TransactionController {

    private final TransactionService transactionService;
    private final ExportService exportService;

    // ─── Routes ADMIN ────────────────────────────────────────────────────────

    // GET /api/transactions?page=0&size=10&type=&status=&startDate=&endDate=&search=
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Toutes les transactions avec filtres (admin, paginé)")
    public ResponseEntity<ApiResponse<PageResponse<TransactionResponse>>> getAllTransactions(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) String type,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String startDate,
        @RequestParam(required = false) String endDate,
        @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(ApiResponse.success("Transactions récupérées",
            transactionService.getAllTransactions(page, size, type, status, startDate, endDate, search)));
    }

    // GET /api/transactions/recent
    @GetMapping("/recent")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "5 dernières transactions (admin)")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getRecentTransactions() {
        return ResponseEntity.ok(ApiResponse.success("Transactions récentes récupérées",
            transactionService.getRecentTransactions()));
    }

    // GET /api/transactions/export/csv
    @GetMapping("/export/csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Exporter les transactions au format CSV")
    public ResponseEntity<byte[]> exportCsv(
        @RequestParam(required = false) String type,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String startDate,
        @RequestParam(required = false) String endDate,
        @RequestParam(required = false) Integer page,
        @RequestParam(required = false) Integer size
    ) {
        try {
            byte[] csvBytes = exportService.exportTransactionsCsv(type, status, startDate, endDate);
            String filename = "transactions_" + LocalDate.now() + ".csv";

            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Erreur lors de l'export CSV : " + e.getMessage());
        }
    }

    // GET /api/transactions/export/pdf
    @GetMapping("/export/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Exporter les transactions au format PDF")
    public ResponseEntity<byte[]> exportPdf(
        @RequestParam(required = false) String type,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String startDate,
        @RequestParam(required = false) String endDate,
        @RequestParam(required = false) Integer page,
        @RequestParam(required = false) Integer size
    ) {
        try {
            byte[] pdfBytes = exportService.exportTransactionsPdf(type, status, startDate, endDate);
            String filename = "transactions_" + LocalDate.now() + ".pdf";

            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'export PDF : " + e.getMessage());
        }
    }

    // ─── Routes CLIENT ───────────────────────────────────────────────────────

    // GET /api/transactions/my?page=0&size=10&type=&status=&startDate=&endDate=
    @GetMapping("/my")
    @Operation(summary = "Transactions de l'utilisateur connecté (paginé)")
    public ResponseEntity<ApiResponse<PageResponse<TransactionResponse>>> getMyTransactions(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) String type,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String startDate,
        @RequestParam(required = false) String endDate,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Mes transactions récupérées",
            transactionService.getUserTransactions(
                userDetails.getUsername(), page, size, type, status, startDate, endDate)));
    }

    // GET /api/transactions/my/recent
    @GetMapping("/my/recent")
    @Operation(summary = "5 dernières transactions de l'utilisateur connecté")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getMyRecentTransactions(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Transactions récentes récupérées",
            transactionService.getUserRecentTransactions(userDetails.getUsername())));
    }

    // GET /api/transactions/{id}
    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une transaction par ID")
    public ResponseEntity<ApiResponse<TransactionResponse>> getTransactionById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Transaction récupérée",
            transactionService.getTransactionById(id)));
    }

    // POST /api/transactions/transfer
    @PostMapping("/transfer")
    @Operation(summary = "Effectuer un virement bancaire")
    public ResponseEntity<ApiResponse<TransactionResponse>> transfer(
        @Valid @RequestBody TransferRequest request,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        TransactionResponse tx = transactionService.transferMoney(request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(
            "Virement effectué avec succès. Référence : " + tx.getReference(), tx));
    }
}
