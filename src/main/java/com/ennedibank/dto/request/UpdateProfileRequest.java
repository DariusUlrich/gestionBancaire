package com.ennedibank.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * DTO pour la mise à jour du profil utilisateur
 */
@Data
public class UpdateProfileRequest {
    private String firstName;
    private String lastName;
    private String phone;
    private String address;
    private String birthDate;
}
