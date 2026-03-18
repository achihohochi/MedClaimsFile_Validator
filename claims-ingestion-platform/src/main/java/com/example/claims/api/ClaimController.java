package com.example.claims.api;

import com.example.claims.domain.Claim;
import com.example.claims.service.ClaimIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class ClaimController {

    private static final Logger log = LoggerFactory.getLogger(ClaimController.class);

    private final ClaimIngestionService ingestionService;

    public ClaimController(ClaimIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping("/claims")
    public ResponseEntity<Map<String, Object>> submitClaim(@RequestBody Claim claim) {
        Map<String, Object> result = ingestionService.process(claim);
        String status = (String) result.get("status");

        if ("ACCEPTED".equals(status)) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(result);
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
        }
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleMalformedJson(HttpMessageNotReadableException ex) {
        log.warn("Malformed JSON received: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                Map.of(
                        "status", "REJECTED",
                        "error", "Malformed JSON payload"
                )
        );
    }
}
