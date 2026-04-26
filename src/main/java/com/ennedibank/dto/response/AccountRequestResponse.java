package com.ennedibank.dto.response;

import com.ennedibank.entity.core.AccountRequest;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountRequestResponse {

    private Long id;
    private Long userId;
    private String userName;
    private String userEmail;
    private String type;
    private String currency;
    private BigDecimal initialBalance;
    private String status;
    private String rejectionReason;
    private Long reviewedById;
    private String reviewedByName;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AccountRequestResponse from(AccountRequest request) {
        return AccountRequestResponse.builder()
            .id(request.getId())
            .userId(request.getUser().getId())
            .userName(request.getUser().getFirstName() + " " + request.getUser().getLastName())
            .userEmail(request.getUser().getEmail())
            .type(request.getType().name())
            .currency(request.getCurrency().name())
            .initialBalance(request.getInitialBalance())
            .status(request.getStatus().name())
            .rejectionReason(request.getRejectionReason())
            .reviewedById(request.getReviewedBy() != null ? request.getReviewedBy().getId() : null)
            .reviewedByName(request.getReviewedBy() != null
                ? request.getReviewedBy().getFirstName() + " " + request.getReviewedBy().getLastName()
                : null)
            .reviewedAt(request.getReviewedAt())
            .createdAt(request.getCreatedAt())
            .updatedAt(request.getUpdatedAt())
            .build();
    }
}
