package com.ennedibank.service;

import com.ennedibank.dto.request.TransferRequest;
import com.ennedibank.dto.response.PageResponse;
import com.ennedibank.dto.response.TransactionResponse;
import com.ennedibank.entity.core.Account;
import com.ennedibank.entity.core.Notification;
import com.ennedibank.entity.core.Transaction;
import com.ennedibank.entity.core.User;
import com.ennedibank.exception.BadRequestException;
import com.ennedibank.exception.ResourceNotFoundException;
import com.ennedibank.repository.core.AccountRepository;
import com.ennedibank.repository.core.NotificationRepository;
import com.ennedibank.repository.core.TransactionRepository;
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
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service des transactions financières - virement, dépôt, retrait
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {
    private static final LocalDateTime MIN_FILTER_DATE = LocalDateTime.of(1970, 1, 1, 0, 0);
    private static final LocalDateTime MAX_FILTER_DATE = LocalDateTime.of(2999, 12, 31, 23, 59, 59);

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final AuditService auditService;

    // ─── Toutes les transactions (admin) ─────────────────────────────────────

    public PageResponse<TransactionResponse> getAllTransactions(
        int page, int size, String type, String status,
        String startDate, String endDate, String search
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("transactionDate").descending());

        Transaction.TransactionType txType = parseEnum(Transaction.TransactionType.class, type);
        Transaction.TransactionStatus txStatus = parseEnum(Transaction.TransactionStatus.class, status);
        LocalDateTime start = startDate != null ? LocalDateTime.parse(startDate + "T00:00:00") : MIN_FILTER_DATE;
        LocalDateTime end = endDate != null ? LocalDateTime.parse(endDate + "T23:59:59") : MAX_FILTER_DATE;

        Page<Transaction> transactions = transactionRepository.findAllWithFilters(
            txType, txStatus, start, end, search, pageable
        );

        return PageResponse.from(transactions.map(TransactionResponse::from));
    }

    // ─── Transactions d'un utilisateur (client) ───────────────────────────────

    public PageResponse<TransactionResponse> getUserTransactions(
        String email, int page, int size, String type, String status,
        String startDate, String endDate
    ) {
        User user = getUser(email);
        Pageable pageable = PageRequest.of(page, size, Sort.by("transactionDate").descending());

        Transaction.TransactionType txType = parseEnum(Transaction.TransactionType.class, type);
        Transaction.TransactionStatus txStatus = parseEnum(Transaction.TransactionStatus.class, status);
        LocalDateTime start = startDate != null ? LocalDateTime.parse(startDate + "T00:00:00") : MIN_FILTER_DATE;
        LocalDateTime end = endDate != null ? LocalDateTime.parse(endDate + "T23:59:59") : MAX_FILTER_DATE;

        Page<Transaction> transactions = transactionRepository.findUserTransactionsWithFilters(
            user.getId(), txType, txStatus, start, end, pageable
        );

        return PageResponse.from(transactions.map(TransactionResponse::from));
    }

    // ─── Transaction par ID ──────────────────────────────────────────────────

    public TransactionResponse getTransactionById(Long id) {
        Transaction tx = transactionRepository.findByIdWithRelations(id);
        if (tx == null) {
            throw new ResourceNotFoundException("Transaction introuvable : " + id);
        }
        return TransactionResponse.from(tx);
    }

    // ─── 5 dernières transactions (admin) ────────────────────────────────────

    public List<TransactionResponse> getRecentTransactions() {
        return transactionRepository.findTop5ByOrderByTransactionDateDesc()
            .stream().map(TransactionResponse::from).collect(Collectors.toList());
    }

    // ─── 5 dernières transactions (client) ───────────────────────────────────

    public List<TransactionResponse> getUserRecentTransactions(String email) {
        User user = getUser(email);
        Pageable top5 = PageRequest.of(0, 5);
        return transactionRepository.findTop5ByUserId(user.getId(), top5)
            .stream().map(TransactionResponse::from).collect(Collectors.toList());
    }

    // ─── VIREMENT BANCAIRE ───────────────────────────────────────────────────

    @Transactional
    public TransactionResponse transferMoney(TransferRequest request, String senderEmail) {
        User sender = getUser(senderEmail);

        // Récupérer et valider le compte source
        Account sourceAccount = accountRepository.findById(request.getFromAccountId())
            .filter(a -> !a.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Compte source introuvable"));

        // Vérifier que le compte appartient bien à l'expéditeur
        if (!sourceAccount.getUser().getId().equals(sender.getId())) {
            auditService.logSecurityEvent("UNAUTHORIZED_TRANSFER",
                "Tentative de virement depuis un compte non possédé par " + senderEmail,
                senderEmail,
                com.ennedibank.entity.audit.SecurityEvent.Severity.HIGH);
            throw new BadRequestException("Accès non autorisé à ce compte");
        }

        // Vérifier que le compte est actif
        if (sourceAccount.getStatus() != Account.AccountStatus.ACTIVE) {
            throw new BadRequestException("Le compte source est " + sourceAccount.getStatus().name().toLowerCase());
        }

        // Récupérer le compte destinataire
        Account destinationAccount = accountRepository
            .findByAccountNumberAndIsDeletedFalse(request.getToAccountNumber())
            .orElseThrow(() -> new ResourceNotFoundException("Compte destinataire introuvable : " + request.getToAccountNumber()));

        // Ne pas permettre le virement vers le même compte
        if (sourceAccount.getId().equals(destinationAccount.getId())) {
            throw new BadRequestException("Impossible de virer vers le même compte");
        }

        // Calculer les frais selon le type de compte
        BigDecimal fees = calculateFees(sourceAccount.getType(), request.getAmount());
        BigDecimal totalDebit = request.getAmount().add(fees);

        // Vérifier le solde suffisant
        if (sourceAccount.getBalance().compareTo(totalDebit) < 0) {
            throw new BadRequestException(
                "Solde insuffisant. Disponible : " + sourceAccount.getBalance() +
                " | Requis : " + totalDebit + " (dont frais : " + fees + ")"
            );
        }

        // Créer la transaction
        Transaction transaction = Transaction.builder()
            .reference(generateReference())
            .type(Transaction.TransactionType.TRANSFER)
            .amount(request.getAmount())
            .fees(fees)
            .currency(sourceAccount.getCurrency())
            .status(Transaction.TransactionStatus.PENDING)
            .description(request.getDescription() != null && !request.getDescription().trim().isEmpty() 
                ? request.getDescription() 
                : String.format("Virement vers %s", request.getBeneficiaryName()))
            .counterpartName(request.getBeneficiaryName())
            .counterpartAccount(request.getToAccountNumber())
            .sourceAccount(sourceAccount)
            .destinationAccount(destinationAccount)
            .build();

        Transaction savedTx = transactionRepository.save(transaction);

        try {
            // Débiter le compte source
            sourceAccount.setBalance(sourceAccount.getBalance().subtract(totalDebit));
            accountRepository.save(sourceAccount);

            // Créditer le compte destinataire
            destinationAccount.setBalance(destinationAccount.getBalance().add(request.getAmount()));
            accountRepository.save(destinationAccount);

            // Marquer la transaction comme complétée
            savedTx.setStatus(Transaction.TransactionStatus.COMPLETED);
            savedTx.setProcessedAt(LocalDateTime.now());
            transactionRepository.save(savedTx);

            // Envoyer des notifications (ne doit jamais bloquer un virement réussi)
            try {
                sendTransferNotifications(sender, destinationAccount.getUser(), savedTx);
            } catch (Exception notifError) {
                log.warn("Notifications non envoyées pour la transaction {} : {}",
                    savedTx.getReference(), notifError.getMessage());
            }

            // Audit
            auditService.logTransaction(sender.getId(),
                sender.getFirstName() + " " + sender.getLastName(),
                savedTx.getId(), "TRANSFER", TransactionResponse.from(savedTx), "127.0.0.1");

            log.info("Virement réussi : {} - {} {} de {} vers {}",
                savedTx.getReference(), request.getAmount(), sourceAccount.getCurrency(),
                sourceAccount.getAccountNumber(), destinationAccount.getAccountNumber());

        } catch (Exception e) {
            // En cas d'erreur : annuler la transaction
            savedTx.setStatus(Transaction.TransactionStatus.FAILED);
            savedTx.setFailureReason(e.getMessage());
            transactionRepository.save(savedTx);

            auditService.logError(sender.getId(),
                sender.getFirstName() + " " + sender.getLastName(),
                "TRANSFER", "transactions", savedTx.getId(), e.getMessage(), "127.0.0.1");

            throw new RuntimeException("Erreur lors du virement : " + e.getMessage());
        }

        return TransactionResponse.from(savedTx);
    }

    // ─── Calcul des frais ────────────────────────────────────────────────────

    private BigDecimal calculateFees(Account.AccountType type, BigDecimal amount) {
        BigDecimal rate = switch (type) {
            case CHECKING, BUSINESS -> new BigDecimal("0.015"); // 1.5%
            case SAVINGS -> new BigDecimal("0.005"); // 0.5%
            case LOAN -> new BigDecimal("0.020"); // 2%
        };
        return amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    // ─── Notifications post-virement ─────────────────────────────────────────

    private void sendTransferNotifications(User sender, User recipient, Transaction tx) {
        // Notification à l'expéditeur
        notificationRepository.save(Notification.builder()
            .title("Virement effectué")
            .message(String.format("Votre virement de %s %s vers %s a été effectué. Ref: %s",
                tx.getAmount(), tx.getCurrency(), tx.getCounterpartName(), tx.getReference()))
            .type(Notification.NotificationType.TRANSACTION)
            .user(sender)
            .actionUrl("/client/transactions")
            .build());

        // Notification au destinataire
        notificationRepository.save(Notification.builder()
            .title("Crédit reçu")
            .message(String.format("Vous avez reçu %s %s de %s. Ref: %s",
                tx.getAmount(), tx.getCurrency(),
                sender.getFirstName() + " " + sender.getLastName(), tx.getReference()))
            .type(Notification.NotificationType.TRANSACTION)
            .user(recipient)
            .actionUrl("/client/transactions")
            .build());
    }

    // ─── Utilitaires ─────────────────────────────────────────────────────────

    private String generateReference() {
        return "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    private User getUser(String email) {
        return userRepository.findByEmailAndIsDeletedFalse(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + email));
    }

    private <T extends Enum<T>> T parseEnum(Class<T> enumClass, String value) {
        if (value == null || value.isBlank()) return null;
        try {
            if (enumClass == Transaction.TransactionType.class) {
                String normalizedType = value.trim().toUpperCase();
                if ("DEBIT".equals(normalizedType)) {
                    normalizedType = "WITHDRAWAL";
                } else if ("CREDIT".equals(normalizedType)) {
                    normalizedType = "DEPOSIT";
                }
                return enumClass.cast(Transaction.TransactionType.valueOf(normalizedType));
            }
            return Enum.valueOf(enumClass, value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
