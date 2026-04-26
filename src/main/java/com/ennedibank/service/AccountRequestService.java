package com.ennedibank.service;

import com.ennedibank.dto.request.CreateAccountRequestSubmission;
import com.ennedibank.dto.request.RejectAccountRequestRequest;
import com.ennedibank.dto.response.AccountRequestResponse;
import com.ennedibank.entity.core.AccountRequest;
import com.ennedibank.entity.core.User;
import com.ennedibank.exception.BadRequestException;
import com.ennedibank.exception.ResourceNotFoundException;
import com.ennedibank.repository.core.AccountRequestRepository;
import com.ennedibank.repository.core.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountRequestService {

    private final AccountRequestRepository accountRequestRepository;
    private final UserRepository userRepository;
    private final AccountService accountService;
    private final AuditService auditService;

    @Transactional
    public AccountRequestResponse submitRequest(CreateAccountRequestSubmission request, String userEmail) {
        User user = findUserByEmail(userEmail);
        if (accountRequestRepository.existsByUserIdAndStatus(user.getId(), AccountRequest.RequestStatus.PENDING)) {
            throw new BadRequestException("Vous avez déjà une demande en attente de validation");
        }

        AccountRequest entity = AccountRequest.builder()
            .user(user)
            .type(parseAccountType(request.getType()))
            .currency(accountService.parseCurrency(request.getCurrency()))
            .initialBalance(request.getInitialBalance())
            .status(AccountRequest.RequestStatus.PENDING)
            .build();

        AccountRequest saved = accountRequestRepository.save(entity);
        auditService.logCreate(user.getId(), userEmail, "account_requests", saved.getId(), AccountRequestResponse.from(saved), "127.0.0.1");
        return AccountRequestResponse.from(saved);
    }

    public List<AccountRequestResponse> getMyRequests(String userEmail) {
        User user = findUserByEmail(userEmail);
        return accountRequestRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
            .stream()
            .map(AccountRequestResponse::from)
            .toList();
    }

    public List<AccountRequestResponse> getPendingRequests() {
        return accountRequestRepository.findByStatusOrderByCreatedAtAsc(AccountRequest.RequestStatus.PENDING)
            .stream()
            .map(AccountRequestResponse::from)
            .toList();
    }

    public List<AccountRequestResponse> getRequestsByStatus(String status) {
        if (status == null || status.isBlank()) {
            return accountRequestRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(AccountRequestResponse::from)
                .toList();
        }

        AccountRequest.RequestStatus parsedStatus;
        try {
            parsedStatus = AccountRequest.RequestStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Statut invalide. Valeurs possibles : PENDING, APPROVED, REJECTED");
        }

        return accountRequestRepository.findByStatusOrderByCreatedAtAsc(parsedStatus)
            .stream()
            .map(AccountRequestResponse::from)
            .toList();
    }

    @Transactional
    public AccountRequestResponse approve(Long requestId, String adminEmail) {
        AccountRequest request = findRequestById(requestId);
        if (request.getStatus() != AccountRequest.RequestStatus.PENDING) {
            throw new BadRequestException("Seules les demandes en attente peuvent être validées");
        }

        User admin = findUserByEmail(adminEmail);
        accountService.createAccountForUser(
            request.getUser(),
            request.getType().name(),
            request.getCurrency().name(),
            request.getInitialBalance()
        );

        AccountRequestResponse oldData = AccountRequestResponse.from(request);
        request.setStatus(AccountRequest.RequestStatus.APPROVED);
        request.setReviewedBy(admin);
        request.setReviewedAt(LocalDateTime.now());
        request.setRejectionReason(null);

        AccountRequest saved = accountRequestRepository.save(request);
        auditService.logUpdate(admin.getId(), adminEmail, "account_requests", saved.getId(), oldData, AccountRequestResponse.from(saved), "127.0.0.1");
        return AccountRequestResponse.from(saved);
    }

    @Transactional
    public AccountRequestResponse reject(Long requestId, RejectAccountRequestRequest rejectRequest, String adminEmail) {
        AccountRequest request = findRequestById(requestId);
        if (request.getStatus() != AccountRequest.RequestStatus.PENDING) {
            throw new BadRequestException("Seules les demandes en attente peuvent être refusées");
        }

        User admin = findUserByEmail(adminEmail);
        AccountRequestResponse oldData = AccountRequestResponse.from(request);

        request.setStatus(AccountRequest.RequestStatus.REJECTED);
        request.setReviewedBy(admin);
        request.setReviewedAt(LocalDateTime.now());
        request.setRejectionReason(rejectRequest.getReason().trim());

        AccountRequest saved = accountRequestRepository.save(request);
        auditService.logUpdate(admin.getId(), adminEmail, "account_requests", saved.getId(), oldData, AccountRequestResponse.from(saved), "127.0.0.1");
        return AccountRequestResponse.from(saved);
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmailAndIsDeletedFalse(email)
            .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
    }

    private AccountRequest findRequestById(Long id) {
        return accountRequestRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Demande introuvable avec l'id : " + id));
    }

    private com.ennedibank.entity.core.Account.AccountType parseAccountType(String rawType) {
        if (rawType == null) {
            throw new BadRequestException("Type de compte invalide");
        }
        String normalized = rawType.trim().toUpperCase();
        return switch (normalized) {
            case "COURANT" -> com.ennedibank.entity.core.Account.AccountType.CHECKING;
            case "EPARGNE", "ÉPARGNE" -> com.ennedibank.entity.core.Account.AccountType.SAVINGS;
            default -> com.ennedibank.entity.core.Account.AccountType.valueOf(normalized);
        };
    }
}
