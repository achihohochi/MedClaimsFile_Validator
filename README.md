# MedClaimsFile_Validator — Claims Ingestion & Validation Platform

## Problem Statement

Healthcare claims processing is a high-volume, regulation-heavy domain where data integrity is non-negotiable. Every claim submitted by a provider must be validated against business rules before it can be trusted. Invalid or malformed claims that slip through can lead to incorrect payments, compliance violations, and audit failures.

In practice, organizations handling regulated data — whether healthcare payors, financial clearinghouses, or government agencies — all face the same core challenge:

> **How do you ingest structured records at scale, validate them reliably, and route accepted and rejected outcomes into separate, traceable storage — without letting bad data contaminate trusted systems?**

While claims clearinghouses perform initial screening and format validation, their checks are not exhaustive. Responsibility for confirming the accuracy, completeness, and regulatory compliance of a claim ultimately rests with the payor. This means payors must maintain their own validation layer — one that enforces business rules, catches errors that upstream systems may miss, and ensures that only fully vetted claims are accepted into adjudication.

This challenge is not unique to healthcare. Any domain that processes regulated, structured data (financial transactions, compliance filings, operational records) requires the same architectural pattern: receive, validate, separate, and store with traceability.

## What This Program Solves

The **Claims Ingestion & Validation Platform (CIVP)** is a local-first MVP that demonstrates this pattern end-to-end:

1. **Receives** healthcare claim submissions via a REST API (`POST /claims`)
2. **Validates** each claim against required-field checks and business rules (e.g., amount must be positive, service date must not be in the future)
3. **Separates** accepted claims from rejected claims — they never mix
4. **Persists** each outcome as a traceable JSON file with timestamps, status, and (for rejections) the specific reasons why
5. **Logs** every processing event for auditability

The system accepts JSON input representing transformed EDI 837 data or modern API-based claim submissions.

### Core Principle

**No record is trusted until validated.**

## Architecture at a Glance

```
Client (curl / Postman)
  → ClaimController        (receive the request)
  → ClaimIngestionService   (orchestrate processing)
  → ClaimValidator           (apply business rules)
  → LocalAcceptedStorage     (persist accepted claims)
  → LocalRejectedStorage     (persist rejected claims)
```

Valid claims are saved to `data/accepted/`. Invalid claims are saved to `data/rejected/` with full error details. Every decision is logged.

## Enterprise Translation

This local MVP maps directly to production-scale regulated-data systems:

| Local MVP | Enterprise Equivalent |
|---|---|
| REST controller | API gateway or cloud function endpoint |
| `data/accepted/` | Governed data lake or trusted storage |
| `data/rejected/` | Dead-letter queue or error quarantine |
| ClaimValidator | Domain rules engine |
| Local logs | Centralized telemetry platform |

The architecture is **domain-agnostic** — the same pattern applies whether the records are healthcare claims, financial transactions, or compliance filings. The records and rules change; the architecture does not.

## Prerequisites

- **Java 21** (OpenJDK)
- **Maven 3.9+**
- **curl** (for manual testing)

### macOS (Homebrew)

```bash
brew install openjdk@21
brew install maven
```

Add to your shell profile (`~/.zshrc` or `~/.bashrc`):

```bash
export JAVA_HOME=$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
```

Then reload: `source ~/.zshrc`

Verify:

```bash
java -version    # should show 21.x
mvn -version     # should show 3.9+
```

## Quick Start

```bash
cd claims-ingestion-platform

# Build and run all tests
mvn clean test

# Start the application
mvn spring-boot:run
```

The server starts on **127.0.0.1:8080** (localhost only).

### Try it out

**Submit a valid claim:**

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

Expected: `202 Accepted` → file created in `data/accepted/`

**Submit an invalid claim:**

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

Expected: `400 Bad Request` with error details → file created in `data/rejected/`

## Testing

The project includes **13 JUnit 5 tests** covering both unit and integration testing:

**10 unit tests** (`ClaimValidatorTest.java`) — validate business rules in isolation:
- Required field checks (claimId, memberId, providerId, diagnosisCode, procedureCode, serviceDate, claimAmount)
- Business rule enforcement (positive amount, date not in future)
- Multiple errors collected together in a single response

**3 integration tests** (`ClaimControllerIntegrationTest.java`) — full HTTP round-trip:
- Valid claim → 202 + file persisted to `data/accepted/`
- Invalid claim → 400 + file persisted to `data/rejected/`
- Malformed JSON → 400 with error message

```bash
# Run all tests
mvn clean test

# Run only unit tests
mvn test -Dtest=ClaimValidatorTest

# Run only integration tests
mvn test -Dtest=ClaimControllerIntegrationTest
```

## Project Structure

```
MedClaimsFile_Validator/
├── README.md                      ← You are here
├── plan/                          ← Design documents
│   ├── PRD.md                     ← Product requirements
│   └── TRD.md                     ← Technical design
└── claims-ingestion-platform/     ← Application source
    ├── pom.xml
    ├── README.md                  ← Additional usage details
    ├── data/
    │   ├── accepted/              ← Validated claims stored here
    │   └── rejected/              ← Failed claims with error details
    └── src/
        ├── main/java/com/example/claims/
        │   ├── ClaimsApplication.java         ← Spring Boot entry point
        │   ├── api/ClaimController.java        ← REST endpoint
        │   ├── domain/                         ← Data models
        │   ├── service/                        ← Validation & orchestration
        │   └── infrastructure/                 ← File persistence
        └── test/java/com/example/claims/
            ├── api/ClaimControllerIntegrationTest.java
            └── service/ClaimValidatorTest.java
```

## Tech Stack

- **Java 21** — runtime and compiler
- **Spring Boot 3.4** — web framework
- **Maven** — build and dependency management
- **Jackson** — JSON serialization/deserialization; enforces `fail-on-unknown-properties=true` so unrecognized fields are rejected immediately as a security measure
- **JUnit 5** — unit and integration testing
- No database, no Docker, no cloud SDK dependencies
