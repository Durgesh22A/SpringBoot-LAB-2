# Campus Equipment Lending API – Spring Boot Final Project

## Overview

Campus Equipment Lending is a RESTful Spring Boot backend that lets a campus lending desk manage physical equipment inventory, review student loan requests, track physical handovers (pickup and return), and send in-app decision notifications.

It follows a layered architecture with DTO boundaries, JWT authentication, role-based and resource-ownership access control, pessimistic locking for atomic reservation conflicts, integration tests, Docker packaging, OpenAPI documentation, and GitHub Actions CI.

## Technologies Used

- Java 17
- Spring Boot 3.4
- Spring Web
- Spring Data JPA / Hibernate
- Spring Security + JWT (`jjwt`)
- PostgreSQL
- H2 Database (integration testing)
- Springdoc OpenAPI (Swagger UI)
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- Docker & Docker Compose
- GitHub Actions CI
- Postman

## Features

### Catalog Module
- Staff create categories and create/update physical equipment items with unique asset tags.
- Students filter active equipment by category and inclusive requested date range.
- Retired equipment remains preserved in loan history and cannot accept new loan requests.

### Loan Workflow & Concurrency Safety
- Students submit loan requests with inclusive `startDate` and `endDate` validation (`endDate >= startDate`).
- Pending requests do **not** reserve inventory.
- Staff approval locks the physical equipment row (`PESSIMISTIC_WRITE`), checks overlapping `APPROVED` or `CHECKED_OUT` loans, reserves dates atomically, and creates an in-app notification in one transaction.
- Staff can decline pending requests (creating an in-app notification).
- Students can cancel their own `PENDING` or `APPROVED` requests before pickup.

### Handover & Access Control
- Staff record pickup for `APPROVED` loans only after verifying the physical item has been returned from any previous loan (`pickupAt` recorded).
- Staff record return for `CHECKED_OUT` loans (`returnedAt` recorded).
- JWT authentication enforces role permissions (`STUDENT` vs `STAFF`) and resource ownership (students cannot view or act on another student's loans or notifications).

## Project Architecture

```text
Controller (/api/v1/*)
    |
    v
Service Interface -> ServiceImpl (@Transactional)
    |
    v
Repository (Spring Data JPA + Pessimistic Locking)
    |
    v
PostgreSQL Database
```

## Prerequisites

1. Java Development Kit (JDK) 17 or newer.
2. PostgreSQL 13 or newer (or Docker Desktop for Docker Compose).
3. Included Maven Wrapper (`./mvnw` or `mvnw.cmd`).
4. Postman or Swagger UI for API testing.

## Running with Docker Compose (Recommended)

```bash
docker compose up --build
```

- API Base URL: `http://localhost:8080`
- Swagger UI (OpenAPI): `http://localhost:8080/swagger-ui.html`
- Health Check: `http://localhost:8080/health`

## Local Setup (Without Docker)

### Step 1: Create the Database

Open PostgreSQL and execute:

```sql
CREATE DATABASE campus_lending;

CREATE USER campus_user
WITH PASSWORD 'your_local_password';

GRANT ALL PRIVILEGES
ON DATABASE campus_lending
TO campus_user;
```

Connect to `campus_lending` and grant schema permissions if needed:

```sql
GRANT ALL ON SCHEMA public TO campus_user;
```

### Step 2: Configure Environment Variables

**Windows PowerShell:**

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/campus_lending"
$env:DB_USERNAME = "campus_user"
$env:DB_PASSWORD = "your_local_password"
$env:DDL_AUTO = "update"
$env:JWT_SECRET = "campus-equipment-lending-jwt-secret-key-at-least-32-chars"
```

**macOS / Linux:**

```bash
export DB_URL="jdbc:postgresql://localhost:5432/campus_lending"
export DB_USERNAME="campus_user"
export DB_PASSWORD="your_local_password"
export DDL_AUTO="update"
export JWT_SECRET="campus-equipment-lending-jwt-secret-key-at-least-32-chars"
```

### Step 3: Run the Application

**Windows:**

```cmd
mvnw.cmd spring-boot:run
```

**macOS / Linux:**

```bash
./mvnw spring-boot:run
```

## Sample Data

On first startup (non-test profile), `DataSeeder` seeds demo accounts and sample inventory automatically. An optional SQL script is also provided at `db/seed-catalog.sql`.

- **Staff 1:** `staff1@campus.edu` / `staff123`
- **Staff 2:** `staff2@campus.edu` / `staff123`
- **Student 1:** `alice@campus.edu` / `student123`
- **Student 2:** `bob@campus.edu` / `student123`
- **Categories:** Cameras, Microphones, Toolkits
- **Items:** `CAM-001` (Sony A7 IV Camera), `CAM-002` (Canon EOS R6 II), `MIC-001` (Rode NTG4+ Shotgun Mic), `TLK-001` (iFixit Pro Tech Toolkit)

## API Documentation

Base URL: `http://localhost:8080`  
Interactive OpenAPI docs: `http://localhost:8080/swagger-ui.html`

### 1. Health & Auth APIs

| HTTP Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/health` | Public | Health check |
| GET | `/api/v1/status` | Public | Service metadata |
| POST | `/api/v1/auth/register` | Public | Register a `STUDENT` account (role is always enforced as `STUDENT`) |
| POST | `/api/v1/auth/staff` | `STAFF` | Provision a new `STAFF` account |
| POST | `/api/v1/auth/login` | Public | Authenticate and receive a JWT |

### 2. Catalog APIs

| HTTP Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/v1/categories` | Authenticated | List all categories |
| POST | `/api/v1/categories` | `STAFF` | Create a category |
| GET | `/api/v1/equipment?categoryId=&startDate=&endDate=` | Authenticated | Filter available active items |
| GET | `/api/v1/equipment/{id}` | Authenticated | Retrieve item by ID |
| POST | `/api/v1/equipment` | `STAFF` | Create a physical equipment unit |
| PUT | `/api/v1/equipment/{id}` | `STAFF` | Update or retire an equipment unit |

### 3. Loan & Notification APIs

| HTTP Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/v1/loans` | `STUDENT` | Submit a loan request (`PENDING`) |
| GET | `/api/v1/loans` | Authenticated | List own loans (`STUDENT`) or all loans (`STAFF`) |
| GET | `/api/v1/loans/{id}` | Owner / `STAFF` | Retrieve loan request details |
| POST | `/api/v1/loans/{id}/approve` | `STAFF` | Atomically approve and notify student |
| POST | `/api/v1/loans/{id}/decline` | `STAFF` | Decline pending request and notify student |
| POST | `/api/v1/loans/{id}/cancel` | Owner `STUDENT` | Cancel own `PENDING` or `APPROVED` loan |
| POST | `/api/v1/loans/{id}/pickup` | `STAFF` | Record pickup (`CHECKED_OUT`) after physical return check |
| POST | `/api/v1/loans/{id}/return` | `STAFF` | Record return (`RETURNED`) with timestamp |
| GET | `/api/v1/notifications` | Authenticated | List own in-app notifications |

### Workflow Rules

- `PENDING` -> `APPROVED` | `DECLINED` | `CANCELLED`
- `APPROVED` -> `CHECKED_OUT` | `CANCELLED`
- `CHECKED_OUT` -> `RETURNED`
- Date ranges are inclusive; `endDate < startDate` returns `400 Bad Request`.

## HTTP Status Codes

| Status Code | Description |
|---|---|
| 200 OK | Successful retrieval or workflow transition |
| 201 Created | Resource successfully created |
| 400 Bad Request | Validation or invalid date range error |
| 401 Unauthorized | Missing or invalid JWT |
| 403 Forbidden | Role or resource ownership violation |
| 404 Not Found | Requested resource does not exist |
| 409 Conflict | Overlapping reservation, invalid transition, retired item, or duplicate record |

## Testing

Integration tests run against an isolated H2 in-memory database (PostgreSQL compatibility mode) and require no external services:

**Windows:**

```cmd
mvnw.cmd clean verify
```

**macOS / Linux:**

```bash
./mvnw clean verify
```

### Included Integration Test Scenarios
0. **Authentication & role escalation protection:** Public registration always assigns `STUDENT` even if `role: STAFF` is sent; only existing `STAFF` can provision new staff accounts via `/api/v1/auth/staff`.
1. **End-to-end flow:** Student filters for a camera, submits a loan request, staff approves, student sees approval notification, staff records pickup and return, and student sees completed loan in history.
2. **Concurrency & ownership failure case:** Two staff members concurrently attempt to approve overlapping requests for the same camera; exactly one succeeds (`200 OK`) and the other returns `409 Conflict`. Another student attempting to read or cancel the winning loan receives `403 Forbidden`.
3. **Physical handover & retirement rules:** Pickup is blocked (`409 Conflict`) until the previous loan for the same unit is returned; retiring an item rejects new requests while preserving loan history.
4. **Cancellation & decline notifications:** Student cancellation before pickup and staff decline notification creation.

### Postman Demo

Import `postman/CampusEquipmentLending.postman_collection.json` into Postman, run the Login requests in `1. Auth` (tokens auto-save to collection variables), and execute the requests in `2. Catalog` and `3. Loan Workflow & Notifications`.

## Repository

GitHub Repository: `https://github.com/Durgesh22A/<your-repo-name>` *(replace with your repository URL after pushing)*

## Author

**Durgesh Kumar**
"# SpringBoot-LAB-2" 
