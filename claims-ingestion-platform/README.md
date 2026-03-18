# Claims Ingestion & Validation Platform (CIVP)

A local-only Java 21 / Spring Boot MVP that accepts healthcare claims over HTTP, validates them against business rules, and routes accepted and rejected claims into separate local folders with full traceability.

## Prerequisites

- **Java 21** (OpenJDK)
- **Maven 3.9+**

### macOS (Homebrew)

```bash
brew install openjdk@21
brew install maven
export JAVA_HOME=$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home
```

## Build & Run

```bash
cd claims-ingestion-platform

# Run tests
mvn clean test

# Start the application
mvn spring-boot:run
```

The server starts on **127.0.0.1:8080** (localhost only — not exposed to the network).

## API

### POST /claims

Submit a healthcare claim for validation.

#### Valid claim example

```bash
curl -X POST http://127.0.0.1:8080/claims \
  -H "Content-Type: application/json" \
  -d '{
    "claimId":"CLM12345",
    "memberId":"MBR67890",
    "providerId":"PRV111",
    "serviceDate":"2026-03-10",
    "diagnosisCode":"E11.9",
    "procedureCode":"99213",
    "claimAmount":250.00
  }'
```

Response: `202 Accepted`
```json
{
  "status": "ACCEPTED",
  "claimId": "CLM12345"
}
```

File created: `data/accepted/CLM12345-accepted.json`

#### Invalid claim example

```bash
curl -X POST http://127.0.0.1:8080/claims \
  -H "Content-Type: application/json" \
  -d '{
    "claimId":"CLM00001",
    "memberId":"MBR67890",
    "providerId":"PRV111",
    "serviceDate":"2030-03-10",
    "diagnosisCode":"",
    "procedureCode":"99213",
    "claimAmount":-5
  }'
```

Response: `400 Bad Request`
```json
{
  "status": "REJECTED",
  "claimId": "CLM00001",
  "errors": [
    "diagnosisCode is required",
    "serviceDate must not be in the future",
    "claimAmount must be greater than 0"
  ]
}
```

File created: `data/rejected/CLM00001-rejected.json`

## Validation Rules

| Rule | Condition |
|---|---|
| claimId | required, not blank |
| memberId | required, not blank |
| providerId | required, not blank |
| diagnosisCode | required, not blank |
| procedureCode | required, not blank |
| serviceDate | required, must not be in the future |
| claimAmount | required, must be > 0 |

All errors are collected and returned together (not fail-fast).

## Project Structure

```
claims-ingestion-platform/
├── pom.xml
├── README.md
├── data/
│   ├── accepted/          # Validated claims stored here
│   └── rejected/          # Failed claims stored here
└── src/
    ├── main/java/com/example/claims/
    │   ├── ClaimsApplication.java        # Spring Boot entry point
    │   ├── api/
    │   │   └── ClaimController.java      # REST endpoint
    │   ├── domain/
    │   │   ├── Claim.java                # Claim data model
    │   │   ├── ProcessedClaimRecord.java # Accepted wrapper
    │   │   ├── RejectedClaimRecord.java  # Rejected wrapper
    │   │   └── ValidationResult.java     # Validation outcome
    │   ├── service/
    │   │   ├── ClaimIngestionService.java # Orchestration
    │   │   └── ClaimValidator.java        # Business rules
    │   └── infrastructure/
    │       ├── LocalAcceptedStorage.java  # File persistence (accepted)
    │       └── LocalRejectedStorage.java  # File persistence (rejected)
    ├── main/resources/
    │   └── application.properties
    └── test/java/com/example/claims/
        ├── api/
        │   └── ClaimControllerIntegrationTest.java
        └── service/
            └── ClaimValidatorTest.java
```

## Architecture

```
Client (curl/Postman)
  → ClaimController (API layer)
  → ClaimIngestionService (orchestration)
  → ClaimValidator (business rules)
  → LocalAcceptedStorage / LocalRejectedStorage (file persistence)
  → data/accepted/ or data/rejected/
```

Each layer has a single responsibility:
- **api** — HTTP entry point, thin delegation
- **service** — orchestration and validation logic
- **domain** — data models and value objects
- **infrastructure** — filesystem persistence

## Enterprise Translation

This local MVP demonstrates the same architecture used in production regulated-data systems:

| Local MVP | Enterprise Analog |
|---|---|
| REST controller | API Gateway or cloud function endpoint |
| `data/accepted/` | Governed data lake or trusted storage |
| `data/rejected/` | Dead-letter queue or error quarantine |
| ClaimValidator | Domain rules engine |
| Local logs | Centralized telemetry platform |

### Clearinghouse Translation

> This application demonstrates a regulated-data pattern: structured records are ingested, validated, separated into accepted or rejected outcomes, and stored with traceability. In a financial domain like Clearinghouse, Inc., the records and rules differ, but the architecture pattern is the same.

The system accepts JSON input representing transformed EDI 837 data or modern API-based claim submissions.

## Security

- Binds to **127.0.0.1 only** — not exposed to the network
- Rejects malformed JSON and unknown properties
- Sanitizes all generated filenames
- No shell execution, no arbitrary deserialization
- No database, no Docker, no cloud SDK dependencies

## Testing

```bash
# Unit + integration tests
mvn clean test

# Run only validator tests
mvn test -Dtest=ClaimValidatorTest

# Run only integration tests
mvn test -Dtest=ClaimControllerIntegrationTest
```
