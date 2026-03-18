# TRD.md — Technical Design for Local Claims Ingestion MVP

## 1. Technical Objective

Implement a **local-only Java application** that accepts healthcare claims over HTTP, validates them, and writes them into accepted or rejected folders. The solution must run safely on a local machine without Azure, Docker, or a database.

The design should still preserve enterprise-friendly architectural boundaries so the system can later be translated into a cloud-based solution.

---

## 2. Technical Stack

### Required
- Java 21
- Maven
- Spring Boot
- Jackson
- JUnit 5
- VS Code

### Optional Local Tools
- curl
- Postman
- Claude Code

### Not Used in MVP
- Docker
- Azure account
- database
- Kafka/RabbitMQ

---

## 3. Security Baseline

This section is mandatory because the application will run on a personal local machine.

### 3.1 Network Safety
- Bind server to `127.0.0.1`
- Default port: `8080`
- Do not bind to `0.0.0.0`

### 3.2 Filesystem Safety
- Write only inside the project directory
- Do not allow user-controlled file paths
- Sanitize generated filenames where appropriate

### 3.3 Input Safety
- Accept only JSON
- Fail fast on malformed payloads
- Limit payload size where practical
- Do not deserialize arbitrary object types

### 3.4 Logging Safety
- Log only what is needed for explainability and debugging
- Avoid dumping entire payloads unnecessarily
- Prefer claim ID and error summary over raw input replay

### 3.5 Runtime Safety
- No shell execution
- No reflection-based plugin loading
- No admin privileges required

---

## 4. High-Level Architecture

```text
Client (curl/Postman)
    -> ClaimController
    -> ClaimIngestionService
    -> ClaimValidator
    -> LocalAcceptedStorage OR LocalRejectedStorage
    -> File system
```

### Architectural Layers
- `api` — HTTP entry point
- `domain` — data models and validation result objects
- `service` — orchestration and business logic
- `infrastructure` — local file persistence

---

## 5. Project Structure

```text
claims-ingestion-platform/
  pom.xml
  README.md
  data/
    accepted/
    rejected/
  src/
    main/
      java/
        com/example/claims/
          ClaimsApplication.java
          api/
            ClaimController.java
          domain/
            Claim.java
            ProcessedClaimRecord.java
            RejectedClaimRecord.java
            ValidationResult.java
          service/
            ClaimIngestionService.java
            ClaimValidator.java
          infrastructure/
            LocalAcceptedStorage.java
            LocalRejectedStorage.java
      resources/
        application.properties
    test/
      java/
        com/example/claims/
          service/
            ClaimValidatorTest.java
```

---

## 6. Domain Model

### Claim
Fields:
- `claimId: String`
- `memberId: String`
- `providerId: String`
- `serviceDate: LocalDate`
- `diagnosisCode: String`
- `procedureCode: String`
- `claimAmount: BigDecimal`

### ValidationResult
Fields:
- `valid: boolean`
- `errors: List<String>`

### ProcessedClaimRecord
Fields:
- original claim
- ingestion timestamp
- status = `ACCEPTED`

### RejectedClaimRecord
Fields:
- original claim or partial payload reference
- ingestion timestamp
- status = `REJECTED`
- validation errors

---

## 7. API Design

### Endpoint
`POST /claims`

### Request Headers
- `Content-Type: application/json`

### Valid Request Example
```json
{
  "claimId": "CLM12345",
  "memberId": "MBR67890",
  "providerId": "PRV111",
  "serviceDate": "2026-03-10",
  "diagnosisCode": "E11.9",
  "procedureCode": "99213",
  "claimAmount": 250.00
}
```

### Success Response
HTTP `202 Accepted`

```json
{
  "status": "ACCEPTED",
  "claimId": "CLM12345"
}
```

### Rejection Response
HTTP `400 Bad Request`

```json
{
  "status": "REJECTED",
  "claimId": "CLM12345",
  "errors": [
    "claimAmount must be greater than 0"
  ]
}
```

---

## 8. Validation Logic

### Required Field Checks
Reject if any of these are null or blank:
- claimId
- memberId
- providerId
- diagnosisCode
- procedureCode

Reject if any of these are null:
- serviceDate
- claimAmount

### Business Rules
- `claimAmount > 0`
- `serviceDate <= LocalDate.now()`

### Validation Strategy
The validator should collect all applicable errors and return them together, rather than failing on only the first one.

---

## 9. Storage Design

### Accepted Storage
Directory:
`data/accepted/`

Filename pattern:
`<claimId>-accepted.json`

File contents:
- claim payload
- ingestion timestamp
- accepted status

### Rejected Storage
Directory:
`data/rejected/`

Filename pattern:
`<claimId>-rejected.json`

File contents:
- claim payload
- ingestion timestamp
- rejected status
- validation errors

### Storage Safety Notes
- If `claimId` is missing, generate a safe fallback filename such as `unknown-<timestamp>.json`
- Strip unsafe filename characters from any generated path segment

---

## 10. Service Orchestration

### ClaimIngestionService Behavior
1. Receive `Claim`
2. Invoke `ClaimValidator`
3. If valid:
   - create `ProcessedClaimRecord`
   - write to accepted storage
   - return accepted result
4. If invalid:
   - create `RejectedClaimRecord`
   - write to rejected storage
   - return rejected result

This service should contain orchestration, not raw validation logic or raw filesystem code.

---

## 11. Logging Design

### Log Events
- application startup
- request received
- validation passed
- validation failed
- accepted file written
- rejected file written
- unexpected errors

### Example Log Shape
```text
INFO  Claim received claimId=CLM12345
INFO  Claim accepted claimId=CLM12345 path=data/accepted/CLM12345-accepted.json
WARN  Claim rejected claimId=CLM99999 errors=[claimAmount must be greater than 0]
```

---

## 12. application.properties

Recommended baseline:

```properties
server.address=127.0.0.1
server.port=8080
spring.jackson.deserialization.fail-on-unknown-properties=true
```

Optional additions if desired:

```properties
spring.mvc.converters.preferred-json-mapper=jackson
```

---

## 13. Build and Run Commands

### Build
```bash
mvn clean test
mvn spring-boot:run
```

### Manual Test — Valid Claim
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

### Manual Test — Invalid Claim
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

---

## 14. Testing Strategy

### Unit Tests
At minimum, test:
- valid claim passes
- negative amount fails
- future service date fails
- missing required fields fail
- multiple errors are returned together

### Manual Verification
After each test request:
- inspect `data/accepted/`
- inspect `data/rejected/`
- confirm file contents match expected status

---

## 15. Explainability Notes

This MVP is intentionally explainable in under 5 minutes:
- the controller receives a claim
- the service orchestrates processing
- the validator decides if it is acceptable
- accepted and rejected records are separated
- local folders simulate trusted storage and error routing

### Enterprise Translation
This same architecture can later be described as:
- controller -> API gateway or function endpoint
- accepted folder -> trusted governed storage
- rejected folder -> error queue or quarantine store
- validator -> domain rules engine

### Clearinghouse Translation
This is how you should explain the connection:
> The application demonstrates a regulated-data pattern: structured records are ingested, validated, separated into accepted or rejected outcomes, and stored with traceability. In a financial domain like Clearinghouse, Inc., the records and rules differ, but the architecture pattern is the same.

---

## 16. Deferred Enhancements

Not for the first MVP, but compatible with the design:
- batch file ingestion
- schema versioning
- request correlation IDs
- masked logging
- cloud storage adapter
- queue adapter
- metrics endpoint
