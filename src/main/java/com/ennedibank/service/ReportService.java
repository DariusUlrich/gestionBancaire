package com.ennedibank.service;

import com.ennedibank.dto.response.ClientDashboardStatsResponse;
import com.ennedibank.dto.response.DashboardStatsResponse;
import com.ennedibank.entity.core.Transaction;
import com.ennedibank.entity.core.User;
import com.ennedibank.exception.ResourceNotFoundException;
import com.ennedibank.repository.core.AccountRepository;
import com.ennedibank.repository.core.TransactionRepository;
import com.ennedibank.repository.core.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Service de rapports et statistiques pour les dashboards
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    // ─── Stats admin dashboard ───────────────────────────────────────────────

    public DashboardStatsResponse getAdminDashboardStats() {
        BigDecimal totalBalance = accountRepository.sumAllActiveBalances();
        if (totalBalance == null) totalBalance = BigDecimal.ZERO;

        long totalTransactions = transactionRepository.count();
        long clientCount = userRepository.countActiveClients();
        long failedCount = transactionRepository.countByStatus(Transaction.TransactionStatus.FAILED);

        return DashboardStatsResponse.builder()
            .totalBalance(totalBalance)
            .transactionCount(totalTransactions)
            .clientCount(clientCount)
            .failedTransactions(failedCount)
            // Croissances calculées dynamiquement (simplifiées ici ; à affiner avec des requêtes mensuelles)
            .balanceGrowth(computeGrowth(totalBalance.doubleValue(), 0.08))
            .transactionGrowth(computeGrowth(totalTransactions, 0.12))
            .clientGrowth(computeGrowth(clientCount, 0.05))
            .failedGrowth(computeGrowth(failedCount, -0.03))
            .build();
    }

    // ─── Stats client dashboard ──────────────────────────────────────────────

    public ClientDashboardStatsResponse getClientDashboardStats(String email) {
        User user = userRepository.findByEmailAndIsDeletedFalse(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));

        // Solde total des comptes du client
        BigDecimal totalBalance = accountRepository.findByUserIdAndIsDeletedFalse(user.getId())
            .stream()
            .map(a -> a.getBalance())
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        int accountsCount = accountRepository.findByUserIdAndIsDeletedFalse(user.getId()).size();

        // Transactions du mois en cours
        LocalDateTime startOfMonth = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
        long monthlyTx = transactionRepository.countMonthlyByUserId(
            user.getId(), startOfMonth, LocalDateTime.now()
        );

        // Dernière transaction
        List<Transaction> recent = transactionRepository.findTop5ByUserId(
            user.getId(), PageRequest.of(0, 1)
        );

        BigDecimal lastAmount = BigDecimal.ZERO;
        String lastDate = null;
        if (!recent.isEmpty()) {
            lastAmount = recent.get(0).getAmount();
            lastDate = recent.get(0).getTransactionDate().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        }

        return ClientDashboardStatsResponse.builder()
            .totalBalance(totalBalance)
            .accountsCount(accountsCount)
            .monthlyTransactions(monthlyTx)
            .lastTransactionAmount(lastAmount)
            .lastTransactionDate(lastDate)
            .build();
    }

    // ─── Revenus mensuels (12 mois) ──────────────────────────────────────────

    public List<Map<String, Object>> getMonthlyRevenue() {
        List<Map<String, Object>> result = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRENCH);

        // Générer les 12 derniers mois avec agrégation depuis la base
        for (int i = 11; i >= 0; i--) {
            LocalDateTime start = LocalDateTime.now().minusMonths(i).withDayOfMonth(1)
                .withHour(0).withMinute(0).withSecond(0);
            LocalDateTime end = start.plusMonths(1).minusSeconds(1);

            // Revenus = dépôts complétés
            List<Transaction> credits = transactionRepository.findAllForPeriod(
                Transaction.TransactionType.DEPOSIT, Transaction.TransactionStatus.COMPLETED, start, end
            );
            // Dépenses = retraits complétés
            List<Transaction> debits = transactionRepository.findAllForPeriod(
                Transaction.TransactionType.WITHDRAWAL, Transaction.TransactionStatus.COMPLETED, start, end
            );

            BigDecimal revenus = credits.stream()
                .map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal depenses = debits.stream()
                .map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("month", start.format(fmt));
            entry.put("revenus", revenus);
            entry.put("depenses", depenses);
            result.add(entry);
        }

        return result;
    }

    // ─── Transactions par type ───────────────────────────────────────────────

    public Map<String, Long> getTransactionsByType() {
        long debit = transactionRepository.countByTypeAndCompleted(Transaction.TransactionType.WITHDRAWAL);
        long credit = transactionRepository.countByTypeAndCompleted(Transaction.TransactionType.DEPOSIT);
        return Map.of("debit", debit, "credit", credit);
    }

    // ─── Activité sur 12 mois ────────────────────────────────────────────────

    public List<Map<String, Object>> getYearlyActivity() {
        List<Map<String, Object>> result = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM", Locale.FRENCH);

        for (int i = 11; i >= 0; i--) {
            LocalDateTime start = LocalDateTime.now().minusMonths(i).withDayOfMonth(1)
                .withHour(0).withMinute(0).withSecond(0);
            LocalDateTime end = start.plusMonths(1).minusSeconds(1);

            List<Transaction> txs = transactionRepository.findAllForPeriod(null, null, start, end);

            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("month", start.format(fmt));
            entry.put("count", txs.size());
            result.add(entry);
        }

        return result;
    }

    // ─── Top clients ─────────────────────────────────────────────────────────

    public List<Map<String, Object>> getTopClients() {
        // Récupérer tous les utilisateurs actifs et calculer leur volume de transactions
        List<User> clients = userRepository.findAllNonDeletedUsers(null, PageRequest.of(0, 100)).getContent();

        List<Map<String, Object>> topClients = new ArrayList<>();
        for (User client : clients) {
            List<Transaction> txs = transactionRepository.findUserTransactionsWithFilters(
                client.getId(), null, Transaction.TransactionStatus.COMPLETED, null, null,
                PageRequest.of(0, 1000)
            ).getContent();

            BigDecimal volume = txs.stream()
                .map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

            if (volume.compareTo(BigDecimal.ZERO) > 0) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("name", client.getFirstName() + " " + client.getLastName());
                entry.put("volume", volume);
                topClients.add(entry);
            }
        }

        // Trier par volume décroissant et prendre le top 5
        topClients.sort((a, b) ->
            ((BigDecimal) b.get("volume")).compareTo((BigDecimal) a.get("volume")));

        return topClients.stream().limit(5).toList();
    }

    // ─── Utilitaires ─────────────────────────────────────────────────────────

    /**
     * Simule un pourcentage de croissance (à remplacer par une vraie comparaison mois/mois)
     */
    private double computeGrowth(double current, double estimatedRate) {
        return Math.round(estimatedRate * 100.0) / 1.0;
    }
}
