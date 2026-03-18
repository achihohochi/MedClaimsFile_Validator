package com.example.claims.service;

import com.example.claims.domain.Claim;
import com.example.claims.domain.ProcessedClaimRecord;
import com.example.claims.domain.RejectedClaimRecord;
import com.example.claims.domain.ValidationResult;
import com.example.claims.infrastructure.LocalAcceptedStorage;
import com.example.claims.infrastructure.LocalRejectedStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ClaimIngestionService {

    private static final Logger log = LoggerFactory.getLogger(ClaimIngestionService.class);

    private final ClaimValidator validator;
    private final LocalAcceptedStorage acceptedStorage;
    private final LocalRejectedStorage rejectedStorage;

    public ClaimIngestionService(ClaimValidator validator,
                                 LocalAcceptedStorage acceptedStorage,
                                 LocalRejectedStorage rejectedStorage) {
        this.validator = validator;
        this.acceptedStorage = acceptedStorage;
        this.rejectedStorage = rejectedStorage;
    }

    public Map<String, Object> process(Claim claim) {
        String claimId = claim.getClaimId() != null ? claim.getClaimId() : "unknown";
        log.info("Claim received claimId={}", claimId);

        ValidationResult result = validator.validate(claim);

        if (result.isValid()) {
            ProcessedClaimRecord record = new ProcessedClaimRecord(claim);
            acceptedStorage.save(record);
            log.info("Claim accepted claimId={}", claimId);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "ACCEPTED");
            response.put("claimId", claimId);
            return response;
        } else {
            RejectedClaimRecord record = new RejectedClaimRecord(claim, result.getErrors());
            rejectedStorage.save(record);
            log.warn("Claim rejected claimId={} errors={}", claimId, result.getErrors());

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "REJECTED");
            response.put("claimId", claimId);
            response.put("errors", result.getErrors());
            return response;
        }
    }
}
