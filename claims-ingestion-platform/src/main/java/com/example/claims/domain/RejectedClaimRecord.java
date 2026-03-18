package com.example.claims.domain;

import java.time.Instant;
import java.util.List;

public class RejectedClaimRecord {

    private final Claim claim;
    private final Instant ingestionTimestamp;
    private final String status = "REJECTED";
    private final List<String> errors;

    public RejectedClaimRecord(Claim claim, List<String> errors) {
        this.claim = claim;
        this.ingestionTimestamp = Instant.now();
        this.errors = List.copyOf(errors);
    }

    public Claim getClaim() {
        return claim;
    }

    public Instant getIngestionTimestamp() {
        return ingestionTimestamp;
    }

    public String getStatus() {
        return status;
    }

    public List<String> getErrors() {
        return errors;
    }
}
