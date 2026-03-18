package com.example.claims.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ClaimControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void cleanDataDirs() throws IOException {
        cleanDir(Path.of("data/accepted"));
        cleanDir(Path.of("data/rejected"));
    }

    private void cleanDir(Path dir) throws IOException {
        if (Files.exists(dir)) {
            try (var stream = Files.list(dir)) {
                stream.filter(p -> p.toString().endsWith(".json"))
                      .forEach(p -> {
                          try { Files.delete(p); } catch (IOException ignored) {}
                      });
            }
        }
    }

    @Test
    void validClaimReturns202AndCreatesAcceptedFile() throws Exception {
        String validJson = """
                {
                    "claimId": "CLM-INT-001",
                    "memberId": "MBR67890",
                    "providerId": "PRV111",
                    "serviceDate": "2026-03-10",
                    "diagnosisCode": "E11.9",
                    "procedureCode": "99213",
                    "claimAmount": 250.00
                }
                """;

        mockMvc.perform(post("/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.claimId").value("CLM-INT-001"));

        Path acceptedFile = Path.of("data/accepted/CLM-INT-001-accepted.json");
        assert Files.exists(acceptedFile) : "Accepted file should exist";
    }

    @Test
    void invalidClaimReturns400AndCreatesRejectedFile() throws Exception {
        String invalidJson = """
                {
                    "claimId": "CLM-INT-002",
                    "memberId": "MBR67890",
                    "providerId": "PRV111",
                    "serviceDate": "2030-03-10",
                    "diagnosisCode": "",
                    "procedureCode": "99213",
                    "claimAmount": -5
                }
                """;

        mockMvc.perform(post("/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.errors").isArray());

        Path rejectedFile = Path.of("data/rejected/CLM-INT-002-rejected.json");
        assert Files.exists(rejectedFile) : "Rejected file should exist";
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        String malformed = "{ this is not valid json }";

        mockMvc.perform(post("/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(malformed))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.error").value("Malformed JSON payload"));
    }
}
