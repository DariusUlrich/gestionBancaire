package com.ennedibank.service;

import com.ennedibank.dto.request.CreateAccountRequest;
import com.ennedibank.dto.response.AccountResponse;
import com.ennedibank.dto.response.PageResponse;
import com.ennedibank.entity.core.Account;
import com.ennedibank.entity.core.User;
import com.ennedibank.exception.BadRequestException;
import com.ennedibank.exception.ResourceNotFoundException;
import com.ennedibank.repository.core.AccountRepository;
import com.ennedibank.repository.core.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Service de gestion des comptes bancaires
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    // ─── Liste paginée (admin) ───────────────────────────────────────────────

    public PageResponse<AccountResponse> getAllAccounts(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Account> accounts = accountRepository.findAllActive(search, pageable);
        Page<AccountResponse> mapped = accounts.map(AccountResponse::from);
        return PageResponse.from(mapped);
    }

    // ─── Récupération par ID ─────────────────────────────────────────────────

    public AccountResponse getAccountById(Long id) {
        Account account = findActiveAccountById(id);
        return AccountResponse.from(account);
    }

    // ─── Comptes du client connecté ──────────────────────────────────────────

    public List<AccountResponse> getUserAccounts(String email) {
        User user = userRepository.findByEmailAndIsDeletedFalse(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        return accountRepository.findByUserIdAndIsDeletedFalse(user.getId())
            .stream()
            .map(AccountResponse::from)
            .collect(Collectors.toList());
    }

    // ─── Solde d'un compte ───────────────────────────────────────────────────

    public Map<String, BigDecimal> getAccountBalance(Long id) {
        Account account = findActiveAccountById(id);
        return Map.of("balance", account.getBalance());
    }

    // ─── Création de compte ──────────────────────────────────────────────────

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request, String adminEmail) {
        User client = userRepository.findById(request.getClientId())
            .filter(u -> !u.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Client introuvable avec l'id : " + request.getClientId()));
        Account saved = createAccountForUser(client, request.getType(), request.getCurrency(), request.getInitialBalance());

        User admin = userRepository.findByEmailAndIsDeletedFalse(adminEmail).orElse(null);
        auditService.logCreate(
            admin != null ? admin.getId() : null, adminEmail,
            "accounts", saved.getId(), AccountResponse.from(saved), "127.0.0.1"
        );

        log.info("Compte créé : {} pour client {}", saved.getAccountNumber(), client.getEmail());
        return AccountResponse.from(saved);
    }

    @Transactional
    public Account createAccountForUser(User user, String type, String currency, BigDecimal initialBalance) {
        BigDecimal openingBalance = initialBalance != null ? initialBalance : BigDecimal.ZERO;
        Account account = Account.builder()
            .accountNumber(generateUniqueAccountNumber())
            .type(parseAccountType(type))
            .balance(openingBalance)
            .available(openingBalance)
            .frozenAmount(BigDecimal.ZERO)
            .currency(parseCurrency(currency))
            .status(Account.AccountStatus.ACTIVE)
            .user(user)
            .build();
        return accountRepository.save(account);
    }

    // ─── Suspension d'un compte ──────────────────────────────────────────────

    @Transactional
    public AccountResponse suspendAccount(Long id, String adminEmail) {
        Account account = findActiveAccountById(id);
        AccountResponse oldData = AccountResponse.from(account);

        account.setStatus(Account.AccountStatus.FROZEN);
        Account saved = accountRepository.save(account);

        User admin = userRepository.findByEmailAndIsDeletedFalse(adminEmail).orElse(null);
        auditService.logUpdate(
            admin != null ? admin.getId() : null, adminEmail,
            "accounts", saved.getId(), oldData, AccountResponse.from(saved), "127.0.0.1"
        );

        return AccountResponse.from(saved);
    }

    // ─── Réactivation d'un compte ────────────────────────────────────────────

    @Transactional
    public AccountResponse activateAccount(Long id, String adminEmail) {
        Account account = accountRepository.findById(id)
            .filter(a -> !a.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Compte introuvable avec l'id : " + id));

        account.setStatus(Account.AccountStatus.ACTIVE);
        Account saved = accountRepository.save(account);

        User admin = userRepository.findByEmailAndIsDeletedFalse(adminEmail).orElse(null);
        auditService.logUpdate(
            admin != null ? admin.getId() : null, adminEmail,
            "accounts", id, "FROZEN", "ACTIVE", "127.0.0.1"
        );

        return AccountResponse.from(saved);
    }

    // ─── Suppression logique ─────────────────────────────────────────────────

    @Transactional
    public void deleteAccount(Long id, String adminEmail) {
        Account account = findActiveAccountById(id);

        // Vérifier que le solde est nul avant suppression
        if (account.getBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new BadRequestException("Impossible de supprimer un compte avec un solde positif (" +
                account.getBalance() + " " + account.getCurrency() + ")");
        }

        AccountResponse deletedData = AccountResponse.from(account);
        account.setDeleted(true);
        account.setStatus(Account.AccountStatus.CLOSED);
        accountRepository.save(account);

        User admin = userRepository.findByEmailAndIsDeletedFalse(adminEmail).orElse(null);
        auditService.logDelete(
            admin != null ? admin.getId() : null, adminEmail,
            "accounts", id, deletedData, "127.0.0.1"
        );

        log.info("Compte soft-deleted : {}", id);
    }

    // ─── Utilitaires ─────────────────────────────────────────────────────────

    public Account findActiveAccountById(Long id) {
        return accountRepository.findById(id)
            .filter(a -> !a.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Compte introuvable avec l'id : " + id));
    }

    public Account findActiveAccountByNumber(String accountNumber) {
        return accountRepository.findByAccountNumberAndIsDeletedFalse(accountNumber)
            .orElseThrow(() -> new ResourceNotFoundException("Compte introuvable : " + accountNumber));
    }

    /**
     * Génère un numéro de compte unique au format ENNEDI-XXXXXXXXXX
     */
    private String generateUniqueAccountNumber() {
        String prefix = "EN";
        Random random = new Random();
        String number;
        do {
            number = prefix + String.format("%014d", (long) (random.nextDouble() * 1_000_000_000_000_00L));
        } while (accountRepository.existsByAccountNumber(number));
        return number;
    }

    public Account.AccountType parseAccountType(String rawType) {
        if (rawType == null) {
            throw new BadRequestException("Type de compte invalide");
        }
        String normalized = rawType.trim().toUpperCase();
        return switch (normalized) {
            case "COURANT" -> Account.AccountType.CHECKING;
            case "EPARGNE", "ÉPARGNE" -> Account.AccountType.SAVINGS;
            default -> Account.AccountType.valueOf(normalized);
        };
    }

    public Account.Currency parseCurrency(String rawCurrency) {
        if (rawCurrency == null) {
            throw new BadRequestException("Devise invalide");
        }
        String normalized = rawCurrency.trim().toUpperCase();
        if ("FCFA".equals(normalized)) {
            return Account.Currency.XAF;
        }
        return Account.Currency.valueOf(normalized);
    }
}
