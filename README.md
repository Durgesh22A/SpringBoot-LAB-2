# Campus Equipment Lending API

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-brightgreen)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)
![CI](https://github.com/Durgesh22A/campus-equipment-lending/actions/workflows/ci.yml/badge.svg)

A production-structured Spring Boot REST API for managing a campus equipment lending desk. Students can browse available cameras, microphones, and toolkits by category and date range, submit reservations, cancel before pickup, and view decision notifications. Staff manage physical inventory, atomically approve or decline requests, and track physical handovers (pickup and return timestamps).

**Repository:** [https://github.com/Durgesh22A/campus-equipment-lending](https://github.com/Durgesh22A/campus-equipment-lending)

---

## Table of Contents

- [Key Capabilities & Business Rules](#key-capabilities--business-rules)
- [Loan Workflow State Machine](#loan-workflow-state-machine)
- [Architecture & Project Structure](#architecture--project-structure)
- [Tech Stack](#tech-stack)
- [Quick Start (Docker Compose)](#quick-start-docker-compose)
- [Local Setup (Without Docker)](#local-setup-without-docker)
- [Sample Seed Data](#sample-seed-data)
- [API Reference](#api-reference)
- [Demo Walkthrough (End-to-End & Failure Cases)](#demo-walkthrough-end-to-end--failure-cases)
- [Testing & CI](#testing--ci)
- [Author](#author)

---

## Key Capabilities & Business Rules

- **Physical Asset Catalog:** Categories group equipment types; each `EquipmentItem` represents a single physical unit with a unique `assetTag`. Retired items are preserved in loan history and rejected from new loan requests.
- **Availability Filtering:** Students filter active equipment by `categoryId` and an inclusive `[startDate, endDate]` window. Invalid ranges (`endDate < startDate` or partial date filters) return `400 Bad Request`.
- **Non-Reserving Pending Requests:** Submitting a loan request creates a `PENDING` record without locking or blocking inventory.
- **Atomic Overlap Protection:** Approving a request acquires a `PESSIMISTIC_WRITE` row lock on the target `EquipmentItem` inside a single transaction, checks for overlapping `APPROVED` or `CHECKED_OUT` loans, transitions the status to `APPROVED`, and writes an in-app notification atomically. Concurrent overlapping approvals result in exactly one `200 OK` and one `409 Conflict`.
- **Physical Handover Verification:** Recording a pickup verifies that no other loan for the same physical unit is still `CHECKED_OUT`, preventing double handover when a previous borrower has not returned the item.
- **Role & Ownership Security (JWT):**
  - Public registration (`POST /api/v1/auth/register`) always assigns `STUDENT` and ignores any client-supplied role.
  - Staff accounts are provisioned via seeded desk accounts or `POST /api/v1/auth/staff` (restricted to existing `STAFF`).
  - Students can only view and cancel their own loans and read their own notifications (`403 Forbidden` otherwise).

---

## Loan Workflow State Machine

```text
                ┌──────────────┐
                │   PENDING    │
                └──────┬───────┘
       ┌───────────────┼───────────────┐
       ▼               ▼               ▼
┌─────────────┐ ┌─────────────┐ ┌─────────────┐
│  DECLINED   │ │  CANCELLED  │ │  APPROVED   │
└─────────────┘ └──────▲──────┘ └──────┬──────┘
                       │               │
                       └───────────────┤ (student cancels before pickup)
                                       ▼
                                ┌─────────────┐
                                │ CHECKED_OUT │ (pickupAt recorded)
                                └──────┬──────┘
                                       ▼
                                ┌─────────────┐
                                │  RETURNED   │ (returnedAt recorded)
                                └─────────────┘
```

- **Inclusive Date Ranges:** A loan from `2027-01-10` to `2027-01-12` overlaps with `2027-01-12` to `2027-01-14`.
- **Notifications:** An in-app notification is automatically created for the student whenever staff **approve** or **decline** a request.

---

## Architecture & Project Structure

```text
Controller (/api/v1/*)  ──▶  Service Interface / ServiceImpl (@Transactional)
                                          │
                                          ▼
                             Repository (Spring Data JPA + Pessimistic Lock)
                                          │
                                          ▼
                                 PostgreSQL / H2 (Test)
```

```text
campus-equipment-lending/
├── .github/workflows/ci.yml              # GitHub Actions CI (runs ./mvnw -B verify)
├── db/seed-catalog.sql                   # Optional PostgreSQL catalog seed script
├── postman/
│   └── CampusEquipmentLending.postman_collection.json
├── src/
│   ├── main/java/com/campus/lending/
│   │   ├── config/                       # DataSeeder & OpenAPI/Swagger JWT config
│   │   ├── controller/                   # Auth, Category, Equipment, Loan, Notification, Health
│   │   ├── dto/                          # Feature-grouped Request/Response DTOs
│   │   ├── exception/                    # Custom exceptions & ApiExceptionHandler
│   │   ├── model/                        # User, Category, EquipmentItem, LoanRequest, Notification
│   │   ├── repository/                   # JPA repositories & pessimistic lock queries
│   │   ├── security/                     # JWT filter, token service & SecurityConfig
│   │   └── service/                      # Service interfaces & Impl/@Transactional classes
│   └── test/java/com/campus/lending/     # End-to-end, concurrency, handover & security tests
├── Dockerfile                            # Multi-stage Maven + Eclipse Temurin 17 build
├── docker-compose.yml                    # PostgreSQL 16 + Spring Boot API stack
└── pom.xml
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language & Runtime | Java 17 |
| Framework | Spring Boot 3.4.5 (Web, Data JPA, Validation, Security) |
| Authentication | Stateless JWT (`jjwt 0.12.6`) + BCrypt |
| Database | PostgreSQL 16 (runtime), H2 in PostgreSQL mode (integration tests) |
| API Documentation | Springdoc OpenAPI 2.8.6 (Swagger UI) & Postman Collection |
| Build & Packaging | Maven Wrapper (`mvnw` / `mvnw.cmd`), Docker, Docker Compose |
| CI/CD | GitHub Actions |

---

## Quick Start (Docker Compose)

Prerequisites: [Docker Desktop](https://www.docker.com/products/docker-desktop/) running with Linux containers enabled.

```bash
git clone [https://github.com/Durgesh22A/campus-equipment-lending.git](https://github.com/Durgesh22A/campus-equipment-lending.git)
cd campus-equipment-lending
docker compose up --build
```

Once `Started CampusLendingApplication` appears in the logs:

- **Health Check:** `http://localhost:8080/health`
- **Swagger UI (OpenAPI):** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON Spec:** `http://localhost:8080/v3/api-docs`

Stop and clean up containers:

```bash
docker compose down
```

---

## Local Setup (Without Docker)

Prerequisites: **JDK 17+** and **PostgreSQL 13+**.

### 1. Create the PostgreSQL Database

```sql
CREATE DATABASE campus_lending;

CREATE USER campus_user WITH PASSWORD 'your_local_password';
GRANT ALL PRIVILEGES ON DATABASE campus_lending TO campus_user;
```

If required by your PostgreSQL version, connect to `campus_lending` and grant schema access:

```sql
GRANT ALL ON SCHEMA public TO campus_user;
```

### 2. Set Environment Variables

**Windows (PowerShell):**

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/campus_lending"
$env:DB_USERNAME = "campus_user"
$env:DB_PASSWORD = "your_local_password"
$env:DDL_AUTO = "update"
$env:JWT_SECRET = "campus-equipment-lending-jwt-secret-key-at-least-32-chars"
```

**Windows (Command Prompt):**

```cmd
set DB_URL=jdbc:postgresql://localhost:5432/campus_lending
set DB_USERNAME=campus_user
set DB_PASSWORD=your_local_password
set DDL_AUTO=update
set JWT_SECRET=campus-equipment-lending-jwt-secret-key-at-least-32-chars
```

**macOS / Linux:**

```bash
export DB_URL="jdbc:postgresql://localhost:5432/campus_lending"
export DB_USERNAME="campus_user"
export DB_PASSWORD="your_local_password"
export DDL_AUTO="update"
export JWT_SECRET="campus-equipment-lending-jwt-secret-key-at-least-32-chars"
```

### 3. Start the Application

```bash
# macOS / Linux
./mvnw spring-boot:run

# Windows
mvnw.cmd spring-boot:run
```

---

## Sample Seed Data

On first startup (any non-`test` profile), `DataSeeder` automatically populates sample users, categories, and physical items. An optional SQL seed script for the catalog is also available in `db/seed-catalog.sql`.

### Demo Accounts

| Role | Name | Email | Password |
|---|---|---|---|
| `STAFF` | Desk Staff 1 | `staff1@campus.edu` | `staff123` |
| `STAFF` | Desk Staff 2 | `staff2@campus.edu` | `staff123` |
| `STUDENT` | Alice Student | `alice@campus.edu` | `student123` |
| `STUDENT` | Bob Student | `bob@campus.edu` | `student123` |

### Seeded Equipment

| Asset Tag | Item Name | Category |
|---|---|---|
| `CAM-001` | Sony A7 IV Camera | Cameras |
| `CAM-002` | Canon EOS R6 II | Cameras |
| `MIC-001` | Rode NTG4+ Shotgun Mic | Microphones |
| `TLK-001` | iFixit Pro Tech Toolkit | Toolkits |

---

## API Reference

Base URL: `http://localhost:8080`  
Pass JWT tokens in the header: `Authorization: Bearer <token>`

### Health & Authentication

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/health` | Public | Plain-text health check |
| `GET` | `/api/v1/status` | Public | Service status & version metadata |
| `POST` | `/api/v1/auth/register` | Public | Register a new `STUDENT` account |
| `POST` | `/api/v1/auth/login` | Public | Authenticate and receive a JWT |
| `POST` | `/api/v1/auth/staff` | `STAFF` | Provision a new `STAFF` account |

### Catalog

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/v1/categories` | Authenticated | List all equipment categories |
| `POST` | `/api/v1/categories` | `STAFF` | Create a new category |
| `GET` | `/api/v1/equipment` | Authenticated | Filter active items (`?categoryId=&startDate=&endDate=`) |
| `GET` | `/api/v1/equipment/{id}` | Authenticated | Retrieve an equipment item by ID |
| `POST` | `/api/v1/equipment` | `STAFF` | Add a physical equipment unit |
| `PUT` | `/api/v1/equipment/{id}` | `STAFF` | Update details or mark an item `retired: true` |

### Loans & Notifications

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/v1/loans` | `STUDENT` | Submit a loan request (`PENDING`) |
| `GET` | `/api/v1/loans` | Authenticated | List own loans (`STUDENT`) or all loans (`STAFF`) |
| `GET` | `/api/v1/loans/{id}` | Owner / `STAFF` | View a specific loan request |
| `POST` | `/api/v1/loans/{id}/approve` | `STAFF` | Atomically reserve dates & notify student |
| `POST` | `/api/v1/loans/{id}/decline` | `STAFF` | Decline pending request & notify student |
| `POST` | `/api/v1/loans/{id}/cancel` | Owner `STUDENT` | Cancel own `PENDING` or `APPROVED` request |
| `POST` | `/api/v1/loans/{id}/pickup` | `STAFF` | Record pickup (`CHECKED_OUT`) after return check |
| `POST` | `/api/v1/loans/{id}/return` | `STAFF` | Record return (`RETURNED`) with timestamp |
| `GET` | `/api/v1/notifications` | Authenticated | List own in-app decision notifications |

### Consistent Error Format

All validation, security, and business-rule errors return a uniform JSON body (`400`, `401`, `403`, `404`, `409`):

```json
{
  "timestamp": "2026-12-23T18:30:00.123456",
  "status": 409,
  "error": "Conflict",
  "message": "Equipment is already reserved for overlapping dates",
  "path": "/api/v1/loans/2/approve"
}
```

---

## Demo Walkthrough (End-to-End & Failure Cases)

You can run the full demo using **Swagger UI** (`http://localhost:8080/swagger-ui.html`) or by importing **`postman/CampusEquipmentLending.postman_collection.json`** into Postman (login requests automatically save `staffToken`, `studentToken`, and `student2Token` to collection variables).

### 1. End-to-End Lending Flow

1. **Login** as Alice (`alice@campus.edu` / `student123`) and Desk Staff 1 (`staff1@campus.edu` / `staff123`).
2. **Filter cameras:** `GET /api/v1/equipment?categoryId=1&startDate=2027-01-10&endDate=2027-01-12` using Alice's token.
3. **Request camera:** `POST /api/v1/loans` with `{"itemId": 1, "startDate": "2027-01-10", "endDate": "2027-01-12"}` → returns `201 Created` (`status: PENDING`).
4. **Approve request:** `POST /api/v1/loans/{id}/approve` using Staff's token → returns `200 OK` (`status: APPROVED`).
5. **Check notification:** `GET /api/v1/notifications` using Alice's token → displays the `APPROVED` notification.
6. **Handover:** Staff calls `POST /api/v1/loans/{id}/pickup` (`CHECKED_OUT`, sets `pickupAt`) and later `POST /api/v1/loans/{id}/return` (`RETURNED`, sets `returnedAt`).
7. **Loan history:** Alice calls `GET /api/v1/loans` and sees the completed loan with both timestamps.

### 2. Conflict & Ownership Verification

1. **Overlapping approvals:** Submit two overlapping `PENDING` requests for `itemId: 1` (one from Alice, one from Bob). When two staff members attempt to approve both, the first succeeds (`200 OK`) and the second returns `409 Conflict`.
2. **Resource ownership:** Call `GET /api/v1/loans/{winningLoanId}` or `POST /api/v1/loans/{winningLoanId}/cancel` using the other student's JWT → returns `403 Forbidden`.
3. **Privilege escalation protection:** Attempt `POST /api/v1/auth/register` with `"role": "STAFF"` → account is created as `STUDENT` and receives `403 Forbidden` on staff endpoints.

---

## Testing & CI

Integration tests run against an isolated H2 in-memory database (PostgreSQL compatibility mode) and require no external database setup:

```bash
# macOS / Linux
./mvnw clean verify

# Windows
mvnw.cmd clean verify
```

### Automated Test Coverage (6 Tests)

- **`CampusLendingApplicationTests`**
  - Verifies Spring Boot application context initialization.
- **`CampusEquipmentLendingIntegrationTests`**
  1. `publicRegistrationAlwaysCreatesStudent_andOnlyStaffCanProvisionStaff` — verifies role-escalation prevention and staff-only provisioning (`401`/`403`/`201`).
  2. `endToEndFlow_filterRequestApproveNotifyPickupReturn` — full catalog filter → loan request → approval → notification → pickup → return → history flow.
  3. `concurrentOverlappingApprovals_onlyOneSucceeds_andOtherStudentCannotAccessWinningLoan` — uses a `CyclicBarrier` across two concurrent threads to prove atomic overlap conflict handling (`200 OK` + `409 Conflict`) and cross-student ownership denial (`403 Forbidden`).
  4. `pickupBlockedUntilPreviousLoanReturned_andRetiredItemRejectsNewRequests` — verifies date validation (`400`), physical-return enforcement on pickup (`409` until returned), and retired equipment rejection (`409`) while retaining history.
  5. `studentCanCancelPendingOrApproved_andDeclineCreatesNotification` — verifies student cancellation before pickup and staff decline notifications.

GitHub Actions (`.github/workflows/ci.yml`) automatically runs `./mvnw -B verify` on every push and pull request to `main`.

---

## Author

**Durgesh Kumar**
