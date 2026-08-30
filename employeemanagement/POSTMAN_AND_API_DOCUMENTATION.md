# Employee Management System API — Complete Feature Guide & Postman Manual

This document provides a comprehensive guide to **all functionalities and REST endpoints** implemented in the **Employee Management System**, complete with **step-by-step Postman instructions**, sample JSON payloads, query parameters, authentication instructions, and batch upload tutorials.

---

## Table of Contents
1. [Overview & Architecture](#1-overview--architecture)
2. [Quick Postman Setup (Authentication & Variables)](#2-quick-postman-setup)
3. [All Project Functionalities & Modules](#3-all-project-functionalities--modules)
4. [Step-by-Step Postman Testing Guide](#4-step-by-step-postman-testing-guide)
   - [Module 1: Department Management](#module-1-department-management)
   - [Module 2: Title Management](#module-2-title-management)
   - [Module 3: Employee Management](#module-3-employee-management)
   - [Module 4: Address Management](#module-4-address-management)
   - [Module 5: Asynchronous Batch Uploads (JSON, CSV, Excel)](#module-5-asynchronous-batch-uploads)
   - [Module 6: Employee Export (CSV & XLSX)](#module-6-employee-export)
   - [Module 7: Cache Management (Ehcache JCache Admin)](#module-7-cache-management)
   - [Module 8: Spring Boot Actuator Endpoints](#module-8-spring-boot-actuator-endpoints)
   - [Module 9: Solr User Access Sync (Spring WebClient)](#module-9-solr-user-access-sync)
5. [Spring MVC Interceptors & Tracing](#5-spring-mvc-interceptors--tracing)
6. [Error Handling & Response Structure](#6-error-handling--response-structure)
7. [Importable Postman Collection](#7-importable-postman-collection)

---

## 1. Overview & Architecture

- **Base URL:** `http://localhost:8080`
- **Security:** Spring Security with **HTTP Basic Authentication** and **Role-Based Access Control (RBAC)**.
- **Interceptors & Tracing:** Spring MVC `HandlerInterceptor` chain for automatic `X-Correlation-ID` extraction/generation, SLF4J MDC context injection, execution performance latency tracking (`X-Response-Time-Millis`), and structured request logging.
- **Aspect-Oriented Programming (AOP):** Declarative execution latency profiling (`@TrackExecutionTime`), service layer structured entry/exit/failure logging (`ServiceLoggingAspect`), slow query/operation threshold alerts, and automatic credential masking.
- **Solr User Ingestion:** Spring **WebClient** (configured with 32 MB buffer) integration with Copart Solr QA cluster (`c_qa04_user_access`) for bulk synchronizing user master data, departments, job titles, login credentials, and two-pass manager hierarchies.
- **Caching:** Ehcache 3.x (JCache standard) for Title (`titleByKey`) and Department (`departmentByCode`) with automated 15-minute background evictions and on-demand cache flushing.
- **Async Batch Processing:** Dedicated `ThreadPoolTaskExecutor` (core: 2, max: 4, queue: 50) parsing JSON, CSV, and XLSX files asynchronously with job tracking and row-level validation reporting.
- **Database:** MySQL with soft-delete mechanics (`status = 'A'` active / `'I'` inactive) and audit logging (`crt_dt`, `crt_user`, `last_upd_dt`, `last_upd_user`).

### User Roles & Permissions
| Role | Permissions |
| :--- | :--- |
| **`ROLE_ADMIN`** | Full access to all operations (Departments, Titles, Employees, Addresses, Batch Uploads, Cache Eviction, Solr Sync). |
| **`ROLE_MANAGER`** | Can create/update/delete Employees & Addresses, perform Employee Batch Uploads, Export Employee lists, and read reference data (Departments, Titles). |
| **`ROLE_EMPLOYEE`** | Read-only access to search and view Employees, Departments, Titles, Addresses, and view batch job statuses. |

### Default Admin Credentials (Auto-seeded)
- **Username:** `arvind`
- **Password:** `admin123`
- **Role:** `ADMIN`

---

## 2. Quick Postman Setup

### Step 1: Create a Postman Environment or Collection Variables
In Postman, set the following collection/environment variables:
- `baseUrl`: `http://localhost:8080`
- `admin_user`: `arvind`
- `admin_pass`: `admin123`

### Step 2: Configure Basic Authentication
1. Click on the **Authorization** tab of your Postman request (or entire collection).
2. Set **Type** to **Basic Auth**.
3. Set **Username**: `arvind` (or `{{admin_user}}`)
4. Set **Password**: `admin123` (or `{{admin_pass}}`)

### Step 3: Set Standard Headers
For JSON requests:
- `Content-Type`: `application/json`
- `Accept`: `application/json`
- `X-Correlation-ID` *(Optional)*: e.g. `req-test-12345` (If omitted, the server automatically generates a UUID and returns it in the response header).

### Step 4: Inspect Response Tracing Headers
Every response returned by the API contains tracking metadata injected by interceptors:
- **`X-Correlation-ID`**: Unique tracking UUID tied to all server-side log lines for this request.
- **`X-Response-Time-Millis`**: Server execution duration in milliseconds.

---

## 3. All Project Functionalities & Modules

| Module | Endpoints | Key Capabilities |
| :--- | :--- | :--- |
| **Departments** | `/departments/**` | Create, Update, Soft-Delete, Search with active employee count calculation, cached lookups. |
| **Titles** | `/titles/**` | Create, Update, Soft-Delete, Search titles by department and country code. |
| **Employees** | `/employees/**` | Create employee with credentials & address, Update profile, Soft-delete, Dynamic multi-criteria search (Specification) with pagination & sorting. |
| **Addresses** | `/addresses/**` | Manage 1-to-1 employee addresses (create, update, soft delete, fetch). |
| **Batch Uploads** | `/{employees\|departments\|titles}/batchupload` | Async upload of bulk records via JSON, CSV, or Excel (.xlsx). Job tracking by `jobId`, non-blocking worker pool, row-by-row validation & error logging. |
| **Export** | `/employees/export` | Stream filtered employee lists directly to `.csv` or `.xlsx` format. |
| **Cache Management** | `/admin/cache/**` | Manual eviction of individual or all Ehcache reference caches. |
| **Actuator** | `/actuator/**` | Application health, metrics, caches, beans, mappings. |
| **Solr User Sync** | `/solr/sync-users` | Trigger live WebClient sync from Copart Solr QA cluster (`c_qa04_user_access`) with two-pass manager resolution. |

---

## 4. Step-by-Step Postman Testing Guide

---

### Module 1: Department Management

#### 1. Create a Department
- **Method:** `POST`
- **URL:** `http://localhost:8080/departments`
- **Auth:** Basic Auth (`ADMIN`)
- **Body (raw JSON):**
```json
{
  "dept_cd": "ENG",
  "cntry_cd": "USA",
  "dept_nm": "Engineering & Technology"
}
```
- **Expected Status:** `201 Created`
- **Sample Response:**
```json
{
  "success": true,
  "message": "department created successfully",
  "data": {
    "deptId": 5,
    "deptCode": "ENG",
    "countryCode": "USA",
    "departmentName": "Engineering & Technology",
    "activeEmployeeCount": 0,
    "status": "A",
    "createdDate": "2026-08-27T11:30:00",
    "lastUpdatedDate": "2026-08-27T11:30:00"
  },
  "errors": null,
  "timestamp": "2026-08-27T11:30:00.123"
}
```

#### 2. Get Department by Code and Country
- **Method:** `GET`
- **URL:** `http://localhost:8080/departments/ENG/USA`
- **Auth:** Basic Auth (Any Role)
- **Expected Status:** `200 OK`

#### 3. Update Department
- **Method:** `PUT`
- **URL:** `http://localhost:8080/departments/ENG/USA`
- **Auth:** Basic Auth (`ADMIN`)
- **Body (raw JSON):**
```json
{
  "dept_cd": "ENG",
  "cntry_cd": "USA",
  "dept_nm": "Software Engineering & Infrastructure"
}
```
- **Expected Status:** `200 OK`

#### 4. Search Departments
- **Method:** `GET`
- **URL:** `http://localhost:8080/departments/search?countryCode=USA&name=Engineering`
- **Auth:** Basic Auth (Any Role)
- **Query Parameters:**
  - `deptCode` (Optional): e.g. `ENG`
  - `countryCode` (Optional): e.g. `USA`
  - `name` (Optional): e.g. `Engineering`
- **Expected Status:** `200 OK`

#### 5. Delete Department (Soft Delete)
- **Method:** `DELETE`
- **URL:** `http://localhost:8080/departments/ENG/USA`
- **Auth:** Basic Auth (`ADMIN`)
- **Expected Status:** `200 OK`

---

### Module 2: Title Management

#### 1. Create a Title
- **Method:** `POST`
- **URL:** `http://localhost:8080/titles`
- **Auth:** Basic Auth (`ADMIN`)
- **Body (raw JSON):**
```json
{
  "dept_cd": "IT",
  "cntry_cd": "USA",
  "cprt_user_ttl": "Senior Cloud Architect"
}
```
- **Expected Status:** `201 Created`

#### 2. Search Titles
- **Method:** `GET`
- **URL:** `http://localhost:8080/titles/search?deptCode=IT&countryCode=USA&titleContains=Cloud`
- **Auth:** Basic Auth (Any Role)
- **Query Parameters:**
  - `deptCode`: `IT`
  - `countryCode`: `USA`
  - `titleContains`: `Cloud`
- **Expected Status:** `200 OK`

#### 3. Update a Title
- **Method:** `PUT`
- **URL:** `http://localhost:8080/titles?deptCode=IT&countryCode=USA&userTitle=Senior Cloud Architect`
- **Auth:** Basic Auth (`ADMIN`)
- **Body (raw JSON):**
```json
{
  "dept_cd": "IT",
  "cntry_cd": "USA",
  "cprt_user_ttl": "Principal Cloud Architect"
}
```
- **Expected Status:** `200 OK`

#### 4. Delete a Title (Soft Delete)
- **Method:** `DELETE`
- **URL:** `http://localhost:8080/titles?deptCode=IT&countryCode=USA&userTitle=Principal Cloud Architect`
- **Auth:** Basic Auth (`ADMIN`)
- **Expected Status:** `200 OK`

---

### Module 3: Employee Management

#### 1. Create a New Employee (with Credentials and Address)
- **Method:** `POST`
- **URL:** `http://localhost:8080/employees`
- **Auth:** Basic Auth (`ADMIN` or `MANAGER`)
- **Body (raw JSON):**
```json
{
  "userEmail": "johndoe@copart.com",
  "userType": "FTE",
  "userTitle": "System Administrator",
  "firstName": "John",
  "middleName": "Robert",
  "lastName": "Doe",
  "preferredName": "Johnny",
  "deptCode": "IT",
  "departmentCategoryCode": "CORP",
  "phoneNumber": "+1-214-555-0199",
  "managerUserId": null,
  "relationshipManagerUserId": null,
  "userCountry": "USA",
  "hireDate": "2025-01-15",
  "userStatus": "ACTIVE",
  "address": {
    "addressLine1": "14185 Dallas Parkway",
    "city": "Dallas",
    "state": "TX",
    "country": "USA",
    "postalCode": "75254"
  },
  "credential": {
    "username": "johndoe",
    "password": "Password123!",
    "role": "EMPLOYEE"
  }
}
```
- **Expected Status:** `201 Created`
- **Validation Rules:**
  - `userEmail`: Must end with `@copart.com` or `@gmail.com`.
  - `userType`: `FTE`, `CONTRACTOR`, or `INTERN`.
  - `userStatus`: `ACTIVE`, `INACTIVE`, or `TERMINATED`.
  - `userCountry`: Must match a 3-letter ISO code (e.g. `USA`).
  - Department and Title must exist and be active in the system.

#### 2. Get Employee by ID
- **Method:** `GET`
- **URL:** `http://localhost:8080/employees/1`
- **Auth:** Basic Auth (Any Role)
- **Expected Status:** `200 OK`

#### 3. Get Employee Title Details
- **Method:** `GET`
- **URL:** `http://localhost:8080/employees/1/title`
- **Auth:** Basic Auth (Any Role)
- **Expected Status:** `200 OK`

#### 4. Search & Filter Employees (with Pagination and Sorting)
- **Method:** `GET`
- **URL:** `http://localhost:8080/employees/search?deptCode=IT&userStatus=ACTIVE&name=John&page=0&size=10&sort=lastName,asc`
- **Auth:** Basic Auth (Any Role)
- **Query Parameters:**
  - `deptCode` (Optional): Filter by department code (e.g., `IT`).
  - `userStatus` (Optional): `ACTIVE`, `INACTIVE`, `TERMINATED`.
  - `name` (Optional): Matches first name, last name, or preferred name.
  - `userCountry` (Optional): e.g. `USA`.
  - `managerUserId` (Optional): Filter direct reports.
  - `hiredFrom` (Optional): `YYYY-MM-DD` (e.g., `2024-01-01`).
  - `hiredTo` (Optional): `YYYY-MM-DD` (e.g., `2026-12-31`).
  - `page` (Optional): Zero-based page index (default: `0`).
  - `size` (Optional): Page size (default: `20`).
  - `sort` (Optional): Field and direction (e.g., `lastName,asc` or `hireDate,desc`).
- **Expected Status:** `200 OK`

#### 5. Update Employee Profile
- **Method:** `PUT`
- **URL:** `http://localhost:8080/employees/1`
- **Auth:** Basic Auth (`ADMIN` or `MANAGER`)
- **Body (raw JSON):**
```json
{
  "userEmail": "johndoe@copart.com",
  "userType": "FTE",
  "userTitle": "System Administrator",
  "firstName": "John",
  "middleName": "Robert",
  "lastName": "Doe",
  "preferredName": "Johnny",
  "deptCode": "IT",
  "departmentCategoryCode": "CORP",
  "phoneNumber": "+1-214-555-9988",
  "managerUserId": null,
  "relationshipManagerUserId": null,
  "userCountry": "USA",
  "hireDate": "2025-01-15",
  "userStatus": "ACTIVE",
  "address": {
    "addressLine1": "5000 Headquarters Drive",
    "city": "Plano",
    "state": "TX",
    "country": "USA",
    "postalCode": "75024"
  }
}
```
- **Expected Status:** `200 OK`

#### 6. Delete Employee (Soft Delete)
- **Method:** `DELETE`
- **URL:** `http://localhost:8080/employees/1`
- **Auth:** Basic Auth (`ADMIN` or `MANAGER`)
- **Expected Status:** `200 OK`

---

### Module 4: Address Management

#### 1. Create / Assign Address to Employee
- **Method:** `POST`
- **URL:** `http://localhost:8080/addresses`
- **Auth:** Basic Auth (`ADMIN` or `MANAGER`)
- **Body (raw JSON):**
```json
{
  "userId": 1,
  "addressLine1": "700 Main Street",
  "city": "Austin",
  "state": "TX",
  "country": "USA",
  "postalCode": "78701"
}
```
- **Expected Status:** `201 Created`

#### 2. Get Employee Address
- **Method:** `GET`
- **URL:** `http://localhost:8080/addresses/1`
- **Auth:** Basic Auth (Any Role)
- **Expected Status:** `200 OK`

#### 3. Update Employee Address
- **Method:** `PUT`
- **URL:** `http://localhost:8080/addresses/1`
- **Auth:** Basic Auth (`ADMIN` or `MANAGER`)
- **Body (raw JSON):**
```json
{
  "addressLine1": "800 Congress Ave",
  "city": "Austin",
  "state": "TX",
  "country": "USA",
  "postalCode": "78701"
}
```
- **Expected Status:** `200 OK`

#### 4. Delete Address (Soft Delete)
- **Method:** `DELETE`
- **URL:** `http://localhost:8080/addresses/1`
- **Auth:** Basic Auth (`ADMIN` or `MANAGER`)
- **Expected Status:** `200 OK`

---

### Module 5: Asynchronous Batch Uploads

The system supports bulk data ingestion asynchronously via **JSON**, **CSV**, or **Excel (.xlsx)**.

#### How Batch Uploads Work:
1. Client POSTs a file via `multipart/form-data`.
2. Controller immediately responds with `202 Accepted` and a `jobId`.
3. Background Worker validates rows, references, constraints, and inserts valid records.
4. Client polls the `GET /{jobId}` status endpoint to see real-time progress, `successCount`, `failureCount`, and detailed row-level error messages.

---

#### A. Batch Upload Departments
1. **Upload File:**
   - **Method:** `POST`
   - **URL:** `http://localhost:8080/departments/batchupload`
   - **Auth:** Basic Auth (`ADMIN`)
   - **Body:** Select **`form-data`**
     - Key: `file` (Change dropdown type from `Text` to `File`)
     - Value: Select your file (e.g. `sample_departments.json` or `.csv` or `.xlsx`)
   - **Expected Status:** `202 Accepted`
   - **Sample Response:**
   ```json
   {
     "jobId": "3f9c6d48-842f-4889-b1d5-bc440cfce4e8",
     "message": "batch upload accepted",
     "statusUrl": "/departments/batchupload/3f9c6d48-842f-4889-b1d5-bc440cfce4e8"
   }
   ```

2. **Check Department Batch Job Status:**
   - **Method:** `GET`
   - **URL:** `http://localhost:8080/departments/batchupload/3f9c6d48-842f-4889-b1d5-bc440cfce4e8`
   - **Expected Status:** `200 OK`
   - **Sample Response:**
   ```json
   {
     "jobId": "3f9c6d48-842f-4889-b1d5-bc440cfce4e8",
     "fileName": "sample_departments.json",
     "status": "COMPLETED",
     "totalRecords": 2,
     "successCount": 2,
     "failureCount": 0,
     "errors": null,
     "submittedAt": "2026-08-27T11:40:00",
     "completedAt": "2026-08-27T11:40:01"
   }
   ```

---

#### B. Batch Upload Titles
1. **Upload File:**
   - **Method:** `POST`
   - **URL:** `http://localhost:8080/titles/batchupload`
   - **Auth:** Basic Auth (`ADMIN`)
   - **Body:** `form-data` with key `file` (File type)
   - **Expected Status:** `202 Accepted`

2. **Check Title Batch Status:**
   - **Method:** `GET`
   - **URL:** `http://localhost:8080/titles/batchupload/{jobId}`
   - **Expected Status:** `200 OK`

---

#### C. Batch Upload Employees
1. **Upload File:**
   - **Method:** `POST`
   - **URL:** `http://localhost:8080/employees/batchupload`
   - **Auth:** Basic Auth (`ADMIN` or `MANAGER`)
   - **Body:** `form-data` with key `file` (File type)
   - **Expected Status:** `202 Accepted`

2. **Check Employee Batch Status:**
   - **Method:** `GET`
   - **URL:** `http://localhost:8080/employees/batchupload/{jobId}`
   - **Expected Status:** `200 OK`

#### Sample Employee Batch JSON Structure:
```json
[
  {
    "userEmail": "alice@gmail.com",
    "userType": "FTE",
    "userTitle": "System Administrator",
    "firstName": "Alice",
    "lastName": "Smith",
    "deptCode": "IT",
    "userCountry": "USA",
    "hireDate": "2024-06-01",
    "userStatus": "ACTIVE",
    "credential": {
      "username": "alice_smith",
      "password": "Password123!",
      "role": "EMPLOYEE"
    }
  }
]
```

---

### Module 6: Employee Export (CSV & XLSX)

Stream or download complete filtered employee lists directly.

#### 1. Export as CSV
- **Method:** `GET`
- **URL:** `http://localhost:8080/employees/export?format=csv&deptCode=IT&userStatus=ACTIVE`
- **Auth:** Basic Auth (`ADMIN` or `MANAGER`)
- **Postman Action:** Click the dropdown next to **Send** and choose **"Send and Download"** to save the `.csv` file.

#### 2. Export as Excel (.xlsx)
- **Method:** `GET`
- **URL:** `http://localhost:8080/employees/export?format=xlsx&deptCode=IT&userStatus=ACTIVE`
- **Auth:** Basic Auth (`ADMIN` or `MANAGER`)
- **Postman Action:** Click **"Send and Download"** to save the `.xlsx` spreadsheet.

---

### Module 7: Cache Management (Ehcache JCache Admin)

The application utilizes Ehcache for high-performance lookup of reference data. You can flush caches on-demand.

#### 1. Evict All Caches
- **Method:** `DELETE`
- **URL:** `http://localhost:8080/admin/cache`
- **Auth:** Basic Auth (`ADMIN`)
- **Expected Status:** `200 OK`
- **Response:**
```json
{
  "message": "caches evicted",
  "caches": ["titleByKey", "departmentByCode"]
}
```

#### 2. Evict Specific Named Cache
- **Method:** `DELETE`
- **URL:** `http://localhost:8080/admin/cache/departmentByCode`
- **Auth:** Basic Auth (`ADMIN`)
- **Expected Status:** `200 OK`

---

### Module 8: Spring Boot Actuator Endpoints

Monitor application health and metrics:
- **Health:** `GET http://localhost:8080/actuator/health` (Auth: Any Role)
- **Metrics:** `GET http://localhost:8080/actuator/metrics` (Auth: Any Role)
- **All Mappings:** `GET http://localhost:8080/actuator/mappings` (Auth: Any Role)
- **Caches:** `GET http://localhost:8080/actuator/caches` (Auth: Any Role)

---

### Module 9: Solr User Access Sync (Spring WebClient)

The application integrates with the **Copart Solr QA Cluster** (`https://c-solr-qa.copart.com/solr/c_qa04_user_access`) via Spring **WebClient** (configured with a 32 MB buffer) to automatically pull user profiles and feed them directly into the local MySQL database.

#### Capabilities & Automatic Ingestion Pipeline:
1. **Dynamic Reference Data Creation**: Automatically detects and creates missing `Department` (`dept_cd`, `cntry_cd`, `dept_nm`) and `Title` (`dept_cd`, `cntry_cd`, `user_ttl`) records.
2. **Employee Master Ingestion**: Upserts employee attributes (email validation, country codes, phone sanitization, hire dates, `UserType`, `EmpStatus`).
3. **User Credential Auto-Provisioning**: Generates login usernames and BCrypt-encoded passwords (`Welcome123!`) with automated role inference (`ROLE_MANAGER` vs `ROLE_EMPLOYEE`).
4. **Two-Pass Self-Referencing Manager Resolution**: Resolves each employee's `user_manager_email` to the corresponding manager's database `userId` and links `mgr_user_id`.

#### 1. Trigger Solr Sync (POST)
- **Method:** `POST`
- **URL:** `http://localhost:8080/solr/sync-users`
- **Auth:** Basic Auth (`ADMIN`)
- **Query Parameters:**
  - `rows` *(Optional, default `3000`)*: Number of Solr documents to fetch.
  - `syncManagers` *(Optional, default `true`)*: Whether to resolve manager employee IDs in Pass 2.
- **Expected Status:** `200 OK`
- **Sample Response:**
```json
{
  "success": true,
  "message": "Successfully synchronized 2867 user records from Solr",
  "data": {
    "success": true,
    "message": "Successfully synchronized 2867 user records from Solr",
    "totalFoundInSolr": 2867,
    "totalProcessed": 2867,
    "departmentsCreated": 42,
    "titlesCreated": 185,
    "employeesCreated": 2867,
    "employeesUpdated": 0,
    "credentialsCreated": 2867,
    "managersLinked": 2410,
    "errors": [],
    "durationMs": 3140
  },
  "errors": null,
  "timestamp": "2026-08-28T16:00:00.123"
}
```

#### 2. Trigger Solr Sync (GET)
- **Method:** `GET`
- **URL:** `http://localhost:8080/solr/sync-users?rows=500`
- **Auth:** Basic Auth (`ADMIN`)
- **Expected Status:** `200 OK`

---

## 5. Spring MVC Interceptors & Tracing

The application features a built-in **Spring MVC Interceptor pipeline** (`WebMvcConfig`) configured for request tracing, performance monitoring, and contextual audit logging.

### Interceptor Execution Pipeline

```text
Incoming Request -> [CorrelationIdInterceptor] -> [RequestLoggingInterceptor] -> Controller Handler
                                                                                       |
Outgoing Response <- [CorrelationIdInterceptor] <- [RequestLoggingInterceptor] <-------+
```

### 1. `CorrelationIdInterceptor` (`Order 1`)
- **Header Supported:** `X-Correlation-ID` (fallback: `X-Request-ID`).
- **Behavior:**
  - If the client supplies an `X-Correlation-ID` header, the system adopts it.
  - If omitted, the server generates a unique UUID (e.g. `3f9c6d48-842f-4889-b1d5-bc440cfce4e8`).
  - Injects `X-Correlation-ID` into the outgoing HTTP response headers.
  - Binds `correlationId` to SLF4J MDC (Mapped Diagnostic Context) so that all subsequent logs on that thread automatically print `[correlationId]`.
  - Automatically cleans up MDC in `afterCompletion` to prevent thread-pool memory/context leaks.

### 2. `RequestLoggingInterceptor` (`Order 2`)
- **Headers Injected:** `X-Response-Time-Millis`
- **Behavior:**
  - Measures total controller execution duration in milliseconds.
  - Resolves client IP address (supporting proxy forwarding via `X-Forwarded-For`).
  - Extracts the authenticated user from Spring Security (`SecurityContextHolder`) and binds `user` to MDC.
  - Logs structured entries for incoming requests and completion statuses (including status code, duration ms, and any exception info).
  - Cleans up `user` MDC context on completion.

### Response Headers Example:
When you execute any request in Postman, check the **Headers** tab in the response pane:
```http
HTTP/1.1 200 OK
Content-Type: application/json
X-Correlation-ID: e1f49633-9118-4b71-b65f-4db7e89cb831
X-Response-Time-Millis: 24
```

---

## 6. Error Handling & Response Structure

All standard responses follow a unified envelope, with automatic `correlationId` tracking for debugging and support ticket triage.

### Successful Response:
```json
{
  "success": true,
  "message": "Operation description",
  "data": { ... },
  "errors": null,
  "timestamp": "2026-08-27T11:00:00"
}
```

### Validation Error Response (`400 Bad Request`):
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "validation failed",
  "path": "/employees",
  "correlationId": "e1f49633-9118-4b71-b65f-4db7e89cb831",
  "timestamp": "2026-08-27T11:00:00",
  "fieldErrors": {
    "userEmail": "Email must be from copart.com or gmail.com",
    "deptCode": "department code is required"
  }
}
```

### Resource Not Found (`404 Not Found`):
```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Employee with id 999 not found",
  "path": "/employees/999",
  "correlationId": "e1f49633-9118-4b71-b65f-4db7e89cb831",
  "timestamp": "2026-08-27T11:00:00",
  "fieldErrors": null
}
```

### Conflict Error (`409 Conflict`):
Returned if an employee with the same email/username already exists or duplicate department/title key is inserted.

---

## 7. Importable Postman Collection

An official, pre-configured **Postman Collection (v2.1)** file named **`Employee_Management_Postman_Collection.json`** is provided in the project root.

### How to Import into Postman:
1. Open **Postman**.
2. Click the **Import** button in the top left header.
3. Drag & drop `Employee_Management_Postman_Collection.json` (located in the project folder).
4. All endpoints, authentication headers, query parameters, and sample bodies will be ready to execute immediately!
