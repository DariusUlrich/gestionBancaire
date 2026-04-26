package com.ennedibank.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

/**
 * DTO pour effectuer un virement bancaire
 */
@Data
public class TransferRequest {

    @NotNull(message = "Le compte source est obligatoire")
    private Long fromAccountId;

    @NotBlank(message = "Le numéro de compte destinataire est obligatoire")
    private String toAccountNumber;

    @NotBlank(message = "Le nom du bénéficiaire est obligatoire")
    private String beneficiaryName;

    @NotNull(message = "Le montant est obligatoire")
    @DecimalMin(value = "1.0", message = "Le montant minimum est 1")
    private BigDecimal amount;

    private String description;
}
