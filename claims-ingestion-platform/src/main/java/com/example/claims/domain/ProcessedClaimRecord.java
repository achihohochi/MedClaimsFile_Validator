package com.example.claims.domain;

import java.time.Instant;

public class ProcessedClaimRecord {

    private final Claim claim;
    private final Instant ingestionTimestamp;
    private final String status = "ACCEPTED";

    public ProcessedClaimRecord(Claim claim) {
        this.claim = claim;
        this.ingestionTimestamp = Instant.now();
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
}
