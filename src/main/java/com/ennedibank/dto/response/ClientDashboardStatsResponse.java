package com.ennedibank.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Statistiques pour le tableau de bord client
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientDashboardStatsResponse {

    private BigDecimal totalBalance;
    private int accountsCount;
    private long monthlyTransactions;
    private BigDecimal lastTransactionAmount;
    private String lastTransactionDate;
}
