# PRD.md — Local Claims Ingestion & Validation Platform

## 1. Document Purpose

This Product Requirements Document defines a **local-first, security-conscious MVP** for a healthcare claims ingestion application that can be built and run entirely on a local machine using VS Code and Claude Code.

The MVP is intentionally designed to be:
- fast to build
- easy to explain to interviewers and peers
- safe to run locally
- architecturally similar to regulated, data-intensive systems used in organizations like CaliPayorHealth, Inc. and Clearinghouse, Inc.

The design emphasizes the same patterns highlighted in the requirements: secure and scalable application development, Java-based APIs and distributed systems, big-data-oriented solution design, and data mesh concepts such as domain ownership and data products. This role explicitly calls for leadership over secure, scalable, high-quality solutions and experience with Java technologies, microservices, APIs, distributed systems, AWS/big data, and data mesh concepts. fileciteturn0file0L6-L12 fileciteturn0file0L14-L22

---

## 2. Product Summary

### Product Name
Claims Ingestion & Validation Platform (CIVP)

### Product Goal
Accept claim submissions through a local API, validate them against core business rules, and route them into either:
- a trusted accepted-data folder, or
- a rejected-data folder with error reasons

### Core Principle
**No record is trusted until validated.**

System accepts JSON input representing transformed EDI 837 data or modern API-based claim submissions.

---

## 3. Primary Use Case

A provider submits a healthcare claim to the application.

The application must:
1. receive the request
2. validate the claim payload
3. determine whether the claim is accepted or rejected
4. persist the result locally
5. log the event for audit and debugging purposes

### Example Input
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

---

## 4. Why This Use Case Was Chosen

This use case is a strong fit because it demonstrates the exact technical behaviors the requirements are likely to care about:
- Java-based service development
- API-driven ingestion
- validation-first system design
- routing of accepted vs rejected data
- clear data ownership boundaries
- secure and explainable architecture

It is also easy to translate conceptually to Clearinghouse, Inc.-style workloads:
- incoming structured data
- rule-based validation
- trusted storage of accepted records
- rejection handling for invalid records
- auditability and traceability

### Clearinghouse Translation
In Clearinghouse, Inc.-like environments, the payload would not be a healthcare claim. It would be some form of regulated or operational financial data. The application pattern remains the same:
- receive structured data
- validate it
- accept or reject it
- preserve a trusted record of what happened

This makes the architecture **domain-agnostic** while still being concrete enough to build quickly.

---

## 5. Product Scope

### In Scope for MVP
- local REST API for claim submission
- JSON request handling
- field validation
- business-rule validation
- file-based storage for accepted claims
- file-based storage for rejected claims
- structured logging
- localhost-only binding for safety
- simple test workflow using curl or Postman

### Out of Scope for MVP
- Azure deployment
- Docker
- databases
- authentication and authorization
- UI/frontend
- batch file ingestion
- AI-assisted mapping
- EDI 837 parsing
- PHI-grade production compliance features

---

## 6. Functional Requirements

### 6.1 Claim Submission API
The system shall expose an HTTP endpoint:
- `POST /claims`

The endpoint shall:
- accept JSON requests
- reject malformed JSON
- return a clear success or rejection response

### 6.2 Validation Requirements
The system shall validate required fields:
- `claimId`
- `memberId`
- `providerId`
- `serviceDate`
- `claimAmount`
- `diagnosisCode`
- `procedureCode`

The system shall enforce business rules:
- `claimAmount` must be greater than `0`
- `serviceDate` must not be in the future
- string fields must not be blank

### 6.3 Accepted Data Handling
If the claim passes validation, the system shall:
- mark the claim as accepted
- write the claim to a local accepted-data folder
- include an ingestion timestamp
- log the successful processing event

### 6.4 Rejected Data Handling
If the claim fails validation, the system shall:
- mark the claim as rejected
- record one or more rejection reasons
- write the rejected payload and errors to a local rejected-data folder
- log the rejection event

### 6.5 Auditability
Every processed request shall generate enough information to answer:
- when was the record received?
- was it accepted or rejected?
- why was it rejected?
- where was it stored?

---

## 7. Non-Functional Requirements

### 7.1 Security
The application must be safe to run on a personal local machine.

Requirements:
- bind only to `127.0.0.1`
- do not expose any port to the network beyond localhost
- store data only within the project directory
- do not require elevated privileges
- do not read unrelated files from the user system
- do not execute shell commands from API input
- reject oversized or malformed requests

### 7.2 Reliability
- accepted claims must not be written to the rejected folder
- rejected claims must not be written to the accepted folder
- application should fail clearly rather than silently corrupt data

### 7.3 Maintainability
- modular Java structure
- separation of API, business logic, and storage logic
- easy future replacement of local storage with cloud adapters

### 7.4 Performance
For local MVP use, the system should return a response within 2 seconds for a normal single-claim submission.

---

## 8. User Personas

### Primary User
Developer building and testing the system locally in VS Code.

### Secondary User
Interview panel or engineering reviewer who needs to understand:
- what the application does
- why it was designed this way
- how it would translate to a regulated enterprise setting

---

## 9. User Stories

### Story 1 — Submit a Valid Claim
As a developer,
I want to post a valid claim,
so that I can confirm the record is accepted and written to the accepted folder.

### Story 2 — Submit an Invalid Claim
As a developer,
I want to post an invalid claim,
so that I can confirm the record is rejected and the reasons are captured.

### Story 3 — Explain the Architecture
As a reviewer,
I want to inspect the code and folders,
so that I can understand how claims move through the system and why the design maps to regulated data-processing environments.

---

## 10. Success Criteria

The MVP is successful if:
- a valid claim can be submitted locally and saved into `data/accepted/`
- an invalid claim can be submitted locally and saved into `data/rejected/`
- the response clearly states accepted or rejected
- the logs clearly show what happened
- the code is simple enough to explain in a short walkthrough
- the architecture can be described as a local analog of a cloud-based ingestion pipeline

---

## 11. Local Directory Model

Expected project data directories:

```text
claims-ingestion-platform/
  data/
    accepted/
    rejected/
```

---

## 12. Risks and Mitigations

### Risk: Overbuilding the MVP
Mitigation: keep to one endpoint, one domain object, one validation path.

### Risk: Exposing the local machine to network traffic
Mitigation: bind to localhost only and do not open firewall ports.

### Risk: Hard-to-explain architecture
Mitigation: keep storage file-based and make request flow visible and inspectable.

### Risk: Mixing business logic and infrastructure
Mitigation: use clear Java packages and interfaces.

---

## 13. Future-State Translation

### Local MVP Today
- local API
- local accepted/rejected folders
- local logs

### Enterprise Analogs Later
- local API -> cloud function or API gateway-backed service
- accepted folder -> data lake or governed storage
- rejected folder -> dead-letter queue or error bucket
- local logs -> centralized telemetry platform

### Clearinghouse Translation
This application can be described as simulating a common regulated-data pattern used in financial environments:
1. ingest structured records
2. validate them against rules
3. route accepted and rejected records separately
4. preserve traceability for operational and audit purposes

That is the explainable bridge between the healthcare claims use case and a Clearinghouse, Inc.-style data system.

---

## 14. Phase Plan

### Phase 1 — Local MVP
- Spring Boot app
- one `POST /claims` endpoint
- local file persistence
- basic validation
- tests

### Phase 2 — Better Simulation
- add batch input file processing
- add schema versioning
- add masking for sensitive identifiers in logs

### Phase 3 — Cloud Translation
- replace local storage adapter with cloud storage adapter
- replace rejected folder with queue-based adapter
- preserve business logic with minimal change
