package com.ennedibank.repository.core;

import com.ennedibank.entity.core.Account;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Repository pour les comptes bancaires
 */
@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByAccountNumberAndIsDeletedFalse(String accountNumber);

    List<Account> findByUserIdAndIsDeletedFalse(Long userId);

    @Query("SELECT a FROM Account a WHERE a.isDeleted = false AND " +
           "(COALESCE(:search, '') = '' OR a.accountNumber LIKE CONCAT('%', :search, '%') " +
           "OR LOWER(a.user.firstName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(a.user.lastName) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Account> findAllActive(@Param("search") String search, Pageable pageable);

    @Query("SELECT SUM(a.balance) FROM Account a WHERE a.isDeleted = false AND a.status = 'ACTIVE'")
    BigDecimal sumAllActiveBalances();

    boolean existsByAccountNumber(String accountNumber);

    @Query("SELECT COUNT(a) FROM Account a WHERE a.isDeleted = false")
    long countActiveAccounts();
}
