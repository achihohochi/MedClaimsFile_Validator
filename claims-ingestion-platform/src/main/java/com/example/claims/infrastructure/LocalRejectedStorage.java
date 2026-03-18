package com.example.claims.infrastructure;

import com.example.claims.domain.RejectedClaimRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class LocalRejectedStorage {

    private static final Logger log = LoggerFactory.getLogger(LocalRejectedStorage.class);
    private static final Path REJECTED_DIR = Path.of("data/rejected");

    private final ObjectMapper objectMapper;

    public LocalRejectedStorage() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public void save(RejectedClaimRecord record) {
        try {
            Files.createDirectories(REJECTED_DIR);
            String claimId = record.getClaim().getClaimId();
            String safeId = sanitizeFilename(claimId);
            Path filePath = REJECTED_DIR.resolve(safeId + "-rejected.json");
            objectMapper.writeValue(filePath.toFile(), record);
            log.info("Rejected file written path={}", filePath);
        } catch (IOException e) {
            log.error("Failed to write rejected claim", e);
            throw new RuntimeException("Failed to persist rejected claim", e);
        }
    }

    private String sanitizeFilename(String input) {
        if (input == null || input.isBlank()) {
            return "unknown-" + System.currentTimeMillis();
        }
        return input.replaceAll("[^a-zA-Z0-9_\\-]", "_");
    }
}
