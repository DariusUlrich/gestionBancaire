package com.ennedibank.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateAccountRequestSubmission {

    @NotBlank(message = "Le type de compte est obligatoire")
    private String type;

    @NotBlank(message = "La devise est obligatoire")
    private String currency;

    @NotNull(message = "Le solde initial est obligatoire")
    @DecimalMin(value = "0.0", message = "Le solde initial ne peut pas être négatif")
    private BigDecimal initialBalance;
}
