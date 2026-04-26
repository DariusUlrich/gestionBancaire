package com.ennedibank.dto.response;

import com.ennedibank.entity.core.Transaction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO de réponse pour les transactions financières
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse {

    private Long id;
    private String reference;
    private String type;
    private BigDecimal amount;
    private BigDecimal fees;
    private String currency;
    private String status;
    private String description;
    private String counterpartName;
    private String counterpartAccount;
    private Long sourceAccountId;
    private String sourceAccountNumber;
    private Long destinationAccountId;
    private String destinationAccountNumber;
    private LocalDateTime transactionDate;
    private LocalDateTime processedAt;
    private String failureReason;

    /**
     * Convertit une entité Transaction en TransactionResponse
     */
    public static TransactionResponse from(Transaction tx) {
        // Calculer le nom et le compte du contrepartie en fonction du type de transaction
        String counterpartName = null;
        String counterpartAccount = null;
        
        if (tx.getType() == Transaction.TransactionType.TRANSFER) {
            if (tx.getDestinationAccount() != null) {
                // Pour un transfert, la contrepartie est le destinataire
                counterpartAccount = tx.getDestinationAccount().getAccountNumber();
                // Récupérer le nom du propriétaire du compte destinataire si disponible
                if (tx.getDestinationAccount().getUser() != null) {
                    counterpartName = tx.getDestinationAccount().getUser().getFirstName() + " " + 
                                     tx.getDestinationAccount().getUser().getLastName();
                }
            }
        }
        
        return TransactionResponse.builder()
            .id(tx.getId())
            .reference(tx.getReference())
            .type(tx.getType().name())
            .amount(tx.getAmount())
            .fees(tx.getFees())
            .currency(tx.getCurrency().name())
            .status(tx.getStatus().name())
            .description(tx.getDescription() != null ? tx.getDescription() : "")
            .counterpartName(counterpartName)
            .counterpartAccount(counterpartAccount)
            .sourceAccountId(tx.getSourceAccount() != null ? tx.getSourceAccount().getId() : null)
            .sourceAccountNumber(tx.getSourceAccount() != null ? tx.getSourceAccount().getAccountNumber() : null)
            .destinationAccountId(tx.getDestinationAccount() != null ? tx.getDestinationAccount().getId() : null)
            .destinationAccountNumber(tx.getDestinationAccount() != null ? tx.getDestinationAccount().getAccountNumber() : null)
            .transactionDate(tx.getTransactionDate())
            .processedAt(tx.getProcessedAt())
            .failureReason(tx.getFailureReason())
            .build();
    }
}
