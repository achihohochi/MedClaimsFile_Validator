package com.example.claims.service;

import com.example.claims.domain.Claim;
import com.example.claims.domain.ValidationResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class ClaimValidator {

    public ValidationResult validate(Claim claim) {
        List<String> errors = new ArrayList<>();

        if (isBlank(claim.getClaimId())) {
            errors.add("claimId is required");
        }
        if (isBlank(claim.getMemberId())) {
            errors.add("memberId is required");
        }
        if (isBlank(claim.getProviderId())) {
            errors.add("providerId is required");
        }
        if (isBlank(claim.getDiagnosisCode())) {
            errors.add("diagnosisCode is required");
        }
        if (isBlank(claim.getProcedureCode())) {
            errors.add("procedureCode is required");
        }

        if (claim.getServiceDate() == null) {
            errors.add("serviceDate is required");
        } else if (claim.getServiceDate().isAfter(LocalDate.now())) {
            errors.add("serviceDate must not be in the future");
        }

        if (claim.getClaimAmount() == null) {
            errors.add("claimAmount is required");
        } else if (claim.getClaimAmount().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("claimAmount must be greater than 0");
        }

        if (errors.isEmpty()) {
            return ValidationResult.success();
        }
        return ValidationResult.failure(errors);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
