package com.ennedibank.repository.core;

import com.ennedibank.entity.core.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository pour les transactions financières
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // Toutes les transactions avec filtres (admin)
    @Query("SELECT t FROM Transaction t WHERE " +
           "(COALESCE(:type, t.type) = t.type) AND " +
           "(COALESCE(:status, t.status) = t.status) AND " +
           "t.transactionDate >= :startDate AND " +
           "t.transactionDate <= :endDate AND " +
           "(COALESCE(:search, '') = '' OR t.reference LIKE CONCAT('%', :search, '%') " +
           "OR LOWER(t.description) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Transaction> findAllWithFilters(
        @Param("type") Transaction.TransactionType type,
        @Param("status") Transaction.TransactionStatus status,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        @Param("search") String search,
        Pageable pageable
    );

    // Transactions d'un utilisateur (client)
    @Query("SELECT t FROM Transaction t WHERE " +
           "(t.sourceAccount.user.id = :userId OR t.destinationAccount.user.id = :userId) AND " +
           "(COALESCE(:type, t.type) = t.type) AND " +
           "(COALESCE(:status, t.status) = t.status) AND " +
           "t.transactionDate >= :startDate AND " +
           "t.transactionDate <= :endDate")
    Page<Transaction> findUserTransactionsWithFilters(
        @Param("userId") Long userId,
        @Param("type") Transaction.TransactionType type,
        @Param("status") Transaction.TransactionStatus status,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        Pageable pageable
    );

    // 5 dernières transactions (admin)
    List<Transaction> findTop5ByOrderByTransactionDateDesc();

    // 5 dernières transactions d'un utilisateur (client)
    @Query("SELECT t FROM Transaction t WHERE " +
           "t.sourceAccount.user.id = :userId OR t.destinationAccount.user.id = :userId " +
           "ORDER BY t.transactionDate DESC")
    List<Transaction> findTop5ByUserId(@Param("userId") Long userId, Pageable pageable);

    // Comptage des transactions échouées
    long countByStatus(Transaction.TransactionStatus status);

    // Comptage mensuel
    @Query("SELECT COUNT(t) FROM Transaction t WHERE " +
           "t.transactionDate >= :startDate AND t.transactionDate <= :endDate " +
           "AND (t.sourceAccount.user.id = :userId OR t.destinationAccount.user.id = :userId)")
    long countMonthlyByUserId(
        @Param("userId") Long userId,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    // Statistiques par type
    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.type = :type AND t.status = 'COMPLETED'")
    long countByTypeAndCompleted(@Param("type") Transaction.TransactionType type);

    // Toutes les transactions pour export (sans relations pour éviter lazy loading)
    @Query(value = "SELECT id, reference, type, amount, fee, currency, status, description, created_at FROM core.transactions", nativeQuery = true)
    List<Object[]> findAllForExport();


    @Query("SELECT t FROM Transaction t WHERE " +
           "(COALESCE(:type, t.type) = t.type) AND " +
           "(COALESCE(:status, t.status) = t.status) AND " +
           "t.transactionDate >= :startDate AND t.transactionDate <= :endDate")
    List<Transaction> findAllForPeriod(
        @Param("type") Transaction.TransactionType type,
        @Param("status") Transaction.TransactionStatus status,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    // Récupérer une transaction avec ses relations chargées
    @Query("SELECT t FROM Transaction t " +
           "LEFT JOIN FETCH t.sourceAccount " +
           "LEFT JOIN FETCH t.destinationAccount " +
           "LEFT JOIN FETCH t.sourceAccount.user " +
           "LEFT JOIN FETCH t.destinationAccount.user " +
           "WHERE t.id = :id")
    Transaction findByIdWithRelations(@Param("id") Long id);
}
