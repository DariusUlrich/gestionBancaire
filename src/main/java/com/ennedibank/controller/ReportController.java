package com.ennedibank.controller;

import com.ennedibank.dto.response.ApiResponse;
import com.ennedibank.dto.response.ClientDashboardStatsResponse;
import com.ennedibank.dto.response.DashboardStatsResponse;
import com.ennedibank.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Contrôleur des rapports et statistiques - /api/reports
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@Tag(name = "Rapports & Statistiques", description = "Données pour les dashboards et graphiques")
public class ReportController {

    private final ReportService reportService;

    // ─── Statistiques admin ──────────────────────────────────────────────────

    // GET /api/reports/dashboard/stats
    @GetMapping("/dashboard/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Statistiques globales pour le dashboard admin")
    public ResponseEntity<ApiResponse<DashboardStatsResponse>> getAdminStats() {
        return ResponseEntity.ok(ApiResponse.success("Statistiques admin récupérées",
            reportService.getAdminDashboardStats()));
    }

    // GET /api/reports/monthly-revenue
    @GetMapping("/monthly-revenue")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Revenus et dépenses mensuels sur 12 mois (Bar Chart)")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getMonthlyRevenue() {
        return ResponseEntity.ok(ApiResponse.success("Revenus mensuels récupérés",
            reportService.getMonthlyRevenue()));
    }

    // GET /api/reports/transactions/by-type
    @GetMapping("/transactions/by-type")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Répartition des transactions par type (Doughnut Chart)")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getTransactionsByType() {
        return ResponseEntity.ok(ApiResponse.success("Répartition par type récupérée",
            reportService.getTransactionsByType()));
    }

    // GET /api/reports/top-clients
    @GetMapping("/top-clients")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Top 5 clients par volume de transactions (Horizontal Bar Chart)")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getTopClients() {
        return ResponseEntity.ok(ApiResponse.success("Top clients récupérés",
            reportService.getTopClients()));
    }

    // GET /api/reports/activity/12months
    @GetMapping("/activity/12months")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Activité transactionnelle sur 12 mois (Line Chart)")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getYearlyActivity() {
        return ResponseEntity.ok(ApiResponse.success("Activité annuelle récupérée",
            reportService.getYearlyActivity()));
    }

    // ─── Statistiques client ─────────────────────────────────────────────────

    // GET /api/reports/client/stats
    @GetMapping("/client/stats")
    @Operation(summary = "Statistiques personnelles pour le dashboard client")
    public ResponseEntity<ApiResponse<ClientDashboardStatsResponse>> getClientStats(
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.success("Statistiques client récupérées",
            reportService.getClientDashboardStats(userDetails.getUsername())));
    }
}
