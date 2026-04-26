package com.ennedibank.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Statistiques pour le tableau de bord administrateur
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsResponse {

    private BigDecimal totalBalance;
    private long transactionCount;
    private long clientCount;
    private long failedTransactions;
    private double balanceGrowth;
    private double transactionGrowth;
    private double clientGrowth;
    private double failedGrowth;
}
