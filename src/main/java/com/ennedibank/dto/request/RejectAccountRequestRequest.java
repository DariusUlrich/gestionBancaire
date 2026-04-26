package com.ennedibank.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RejectAccountRequestRequest {

    @NotBlank(message = "Le motif de rejet est obligatoire")
    private String reason;
}
