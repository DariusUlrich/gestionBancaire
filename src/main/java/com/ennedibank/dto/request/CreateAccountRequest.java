package com.ennedibank.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

/**
 * DTO pour la création d'un compte bancaire
 */
@Data
public class CreateAccountRequest {
    @NotNull(message = "L'identifiant client est obligatoire")
    private Long clientId;

    @NotNull(message = "Le type de compte est obligatoire")
    private String type;

    @NotNull(message = "La devise est obligatoire")
    private String currency;

    @NotNull(message = "Le solde initial est obligatoire")
    @DecimalMin(value = "0.0", message = "Le solde initial ne peut pas être négatif")
    private BigDecimal initialBalance;
}
