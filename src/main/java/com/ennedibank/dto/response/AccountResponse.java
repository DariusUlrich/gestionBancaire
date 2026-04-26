package com.ennedibank.dto.response;

import com.ennedibank.entity.core.Account;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO de réponse pour les comptes bancaires
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountResponse {

    private Long id;
    private String accountNumber;
    private String type;
    private BigDecimal balance;
    private String currency;
    private String status;
    private Long clientId;
    private String clientName;
    private String clientEmail;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Convertit une entité Account en AccountResponse
     */
    public static AccountResponse from(Account account) {
        return AccountResponse.builder()
            .id(account.getId())
            .accountNumber(account.getAccountNumber())
            .type(account.getType().name())
            .balance(account.getBalance())
            .currency(account.getCurrency().name())
            .status(account.getStatus().name())
            .clientId(account.getUser().getId())
            .clientName(account.getUser().getFirstName() + " " + account.getUser().getLastName())
            .clientEmail(account.getUser().getEmail())
            .createdAt(account.getCreatedAt())
            .updatedAt(account.getUpdatedAt())
            .build();
    }
}
