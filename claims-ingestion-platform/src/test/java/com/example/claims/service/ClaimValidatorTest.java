package com.example.claims.service;

import com.example.claims.domain.Claim;
import com.example.claims.domain.ValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ClaimValidatorTest {

    private ClaimValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ClaimValidator();
    }

    private Claim validClaim() {
        Claim claim = new Claim();
        claim.setClaimId("CLM12345");
        claim.setMemberId("MBR67890");
        claim.setProviderId("PRV111");
        claim.setServiceDate(LocalDate.now().minusDays(1));
        claim.setDiagnosisCode("E11.9");
        claim.setProcedureCode("99213");
        claim.setClaimAmount(new BigDecimal("250.00"));
        return claim;
    }

    @Test
    void validClaimPasses() {
        ValidationResult result = validator.validate(validClaim());
        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
    }

    @Test
    void negativeAmountIsRejected() {
        Claim claim = validClaim();
        claim.setClaimAmount(new BigDecimal("-5.00"));
        ValidationResult result = validator.validate(claim);
        assertFalse(result.isValid());
        assertTrue(result.getErrors().contains("claimAmount must be greater than 0"));
    }

    @Test
    void zeroAmountIsRejected() {
        Claim claim = validClaim();
        claim.setClaimAmount(BigDecimal.ZERO);
        ValidationResult result = validator.validate(claim);
        assertFalse(result.isValid());
        assertTrue(result.getErrors().contains("claimAmount must be greater than 0"));
    }

    @Test
    void futureServiceDateIsRejected() {
        Claim claim = validClaim();
        claim.setServiceDate(LocalDate.now().plusDays(30));
        ValidationResult result = validator.validate(claim);
        assertFalse(result.isValid());
        assertTrue(result.getErrors().contains("serviceDate must not be in the future"));
    }

    @Test
    void todayServiceDateIsAccepted() {
        Claim claim = validClaim();
        claim.setServiceDate(LocalDate.now());
        ValidationResult result = validator.validate(claim);
        assertTrue(result.isValid());
    }

    @Test
    void missingClaimIdIsRejected() {
        Claim claim = validClaim();
        claim.setClaimId(null);
        ValidationResult result = validator.validate(claim);
        assertFalse(result.isValid());
        assertTrue(result.getErrors().contains("claimId is required"));
    }

    @Test
    void blankDiagnosisCodeIsRejected() {
        Claim claim = validClaim();
        claim.setDiagnosisCode("");
        ValidationResult result = validator.validate(claim);
        assertFalse(result.isValid());
        assertTrue(result.getErrors().contains("diagnosisCode is required"));
    }

    @Test
    void missingServiceDateIsRejected() {
        Claim claim = validClaim();
        claim.setServiceDate(null);
        ValidationResult result = validator.validate(claim);
        assertFalse(result.isValid());
        assertTrue(result.getErrors().contains("serviceDate is required"));
    }

    @Test
    void missingClaimAmountIsRejected() {
        Claim claim = validClaim();
        claim.setClaimAmount(null);
        ValidationResult result = validator.validate(claim);
        assertFalse(result.isValid());
        assertTrue(result.getErrors().contains("claimAmount is required"));
    }

    @Test
    void multipleErrorsAreCollected() {
        Claim claim = new Claim();
        // All fields null — should collect multiple errors
        ValidationResult result = validator.validate(claim);
        assertFalse(result.isValid());
        assertTrue(result.getErrors().size() >= 5, "Expected at least 5 errors for fully empty claim");
        assertTrue(result.getErrors().contains("claimId is required"));
        assertTrue(result.getErrors().contains("memberId is required"));
        assertTrue(result.getErrors().contains("serviceDate is required"));
        assertTrue(result.getErrors().contains("claimAmount is required"));
    }
}
