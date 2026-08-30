# Employee Management System

A production-grade, enterprise RESTful backend built with **Spring Boot** and **Java 21**. This project demonstrates clean architecture, multi-tenant reference data caching, asynchronous bulk batch ingestion, distributed request tracing, declarative AOP profiling, role-based security, and dynamic JPA criteria filtering.

---

## 🛠️ Technology Stack

| Category | Technologies / Libraries |
| :--- | :--- |
| **Language & Framework** | Java 21, Spring Boot |
| **Persistence & Database** | Spring Data JPA, Hibernate ORM, MySQL |
| **Security** | Spring Security 6 (HTTP Basic, Stateless RBAC, BCrypt) |
| **Caching** | Spring Cache Abstraction, JCache (JSR-107), Ehcache 3.x |
| **Async & Batch Processing** | Spring `@Async`, ThreadPoolTaskExecutor, Apache POI 5.5.x, Jackson |
| **External Integration** | Spring WebFlux `WebClient` (Reactive HTTP client) |
| **Mapping & Validation** | MapStruct 1.6.3, Lombok, Jakarta Bean Validation |
| **Observability & Logging** | Spring AOP (AspectJ), Spring MVC Interceptors, SLF4J MDC, Spring Boot Actuator |
| **Testing** | Spring Boot Test, Spring MVC Test, Spring Data JPA Test |

---

## 🌟 Spring Boot Concepts Implemented

### 1. Spring Data JPA & Hibernate
- **Audited Base Entity:** Common superclass (`@MappedSuperclass`) providing automatic timestamping (`@CreationTimestamp`, `@UpdateTimestamp`), audit user tracking, and lifecycle hooks (`@PrePersist`).
- **Soft Deletion Pattern:** Logical record deactivation (`status = 'A'` active / `'I'` inactive) across all tables to preserve historical integrity.
- **Dynamic Multi-Criteria Search (`Specification`):** Type-safe dynamic filtering using Spring Data JPA `JpaSpecificationExecutor` and JPA Criteria API (`CriteriaBuilder`, `Predicate`, `Root`) supporting wildcard search, date ranges, and category matching.
- **Pagination & Sorting:** Efficient database-level pagination and sorting using `Pageable`, `Page<T>`, and `@PageableDefault`.
- **Declarative Transactions:** Fine-grained transaction boundaries via `@Transactional(readOnly = true)` and write transactions.

### 2. Spring Security & RBAC (Role-Based Access Control)
- **Stateless Architecture:** SecurityFilterChain configured with `SessionCreationPolicy.STATELESS` and CSRF disabled for RESTful endpoints.
- **Custom User Details Service:** Custom `UserDetailsService` and `UserDetails` implementation mapped to the `UserCredential` database entity.
- **Hierarchical Access Rules:** Granular endpoint authorization configured via `SecurityFilterChain` and `@EnableMethodSecurity`:
  - `ROLE_ADMIN`: Full administrative control across all domains, cache flushing, and external sync.
  - `ROLE_MANAGER`: CRUD access for employees and addresses, batch uploads, and exports.
  - `ROLE_EMPLOYEE`: Read-only access to view profile data, departments, titles, and job statuses.
- **Password Hashing:** Secure credential encryption using `BCryptPasswordEncoder`.

### 3. Aspect-Oriented Programming (Spring AOP)
- **Declarative Execution Profiling (`@TrackExecutionTime`):** Custom `@Around` aspect (`PerformanceLoggingAspect`) measuring execution time with automatic warnings when operations exceed configurable threshold limits (`slowThresholdMs`).
- **Structured Service Auditing:** Global `@Before`, `@AfterReturning`, and `@AfterThrowing` aspect (`ServiceLoggingAspect`) capturing method inputs, execution summaries, and exceptions.
- **Sensitive Data Masking:** Automated log sanitization in AOP interceptors preventing passwords and credentials from leaking into log files.

### 4. Distributed Tracing & Interceptors (Spring MVC)
- **Correlation ID Tracking:** Custom `CorrelationIdInterceptor` (`HandlerInterceptor`) that extracts or generates a unique `X-Correlation-ID`, binds it to the SLF4J **MDC** context, and returns it in response headers.
- **Latency Monitoring:** `RequestLoggingInterceptor` measuring end-to-end HTTP request latency and stamping the `X-Response-Time-Millis` header.
- **MDC-Aware Logging:** Unified logging format in `application.properties` including thread names, correlation IDs, and authenticated usernames in all log entries.

### 5. Multi-Level Caching & Automated Scheduling
- **JCache / Ehcache 3 Integration:** Second-level reference data caching (`departmentByCode`, `titleByKey`) configured via `ehcache.xml` and `@EnableCaching`.
- **Cache Annotations:** Strategic use of `@Cacheable`, `@CachePut`, and `@CacheEvict` for instantaneous reference lookups.
- **Automated Cache Eviction Scheduler:** Periodic background eviction via `@Scheduled(fixedRate = ...)` with `RefDataCacheEvictionScheduler`.
- **Admin Cache Control:** Dedicated REST endpoints for programmatic on-demand cache flushing.

### 6. Asynchronous Processing & Multi-Format Batch Ingestion
- **Dedicated Thread Pool:** Custom `ThreadPoolTaskExecutor` bean (`batchUploadExecutor`) with bounded queue and concurrency controls (`@EnableAsync`, `@Async`).
- **Multi-Format Ingestion:** Asynchronous workers parsing bulk files in **JSON**, **CSV**, and **Excel (.xlsx)** via Apache POI.
- **Job Lifecycle Tracking:** Persistent `BatchUploadJob` tracking (`PENDING`, `IN_PROGRESS`, `COMPLETED`, `FAILED`) with row-level validation and error capture.

### 7. Reactive WebClient & External System Ingestion
- **Spring WebFlux WebClient:** Non-blocking HTTP client with expanded memory buffers (32 MB) connecting to external Copart Solr QA clusters.
- **Two-Pass Ingestion Engine:** Live data sync orchestrator that auto-provisions missing departments/titles, upserts employee records, generates user credentials, and resolves manager hierarchies in a second pass.

### 8. Clean DTO Layer & Compile-Time Mapping
- **MapStruct Integration:** Zero-reflection, high-performance object mapping between Entities and DTOs (`@Mapper(componentModel = "spring")`) paired with Lombok bindings.
- **Input Validation:** Strict validation rules using Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@Email`, `@Pattern`, `@Size`, `@PastOrPresent`).

### 9. Centralized Error Handling
- **Global Controller Advice:** Centralized `@RestControllerAdvice` (`GlobalExceptionHandler`) intercepting standard Spring and custom domain exceptions.
- **Standardized Response Envelope:** Consistent response payloads (`ApiResponse<T>` and `ErrorResponse`) containing HTTP status codes, localized messages, timestamps, request URIs, field validation errors, and correlation IDs.

---

## 🏛️ System Architecture

```
                                  +-----------------------+
                                  |   HTTP Client / Web   |
                                  +-----------+-----------+
                                              |
                                              v
                               +-----------------------------+
                               |    Spring Security Filter   |
                               | (Stateless RBAC / BCrypt)   |
                               +--------------+--------------+
                                              |
                                              v
                               +-----------------------------+
                               |   Spring MVC Interceptors   |
                               | (Correlation ID & MDC Logs) |
                               +--------------+--------------+
                                              |
                                              v
                               +-----------------------------+
                               |     REST Controllers Layer   |
                               | (DTO Validation & Envelopes)|
                               +--------------+--------------+
                                              |
                                              v
                 +----------------------------+----------------------------+
                 |                            |                            |
                 v                            v                            v
   +---------------------------+ +--------------------------+ +--------------------------+
   |   AOP Performance Aspect  | |   Asynchronous Workers   | |   WebClient External Sync|
   | (@TrackExecutionTime, MDC)| | (@Async ThreadPool, POI) | | (Solr Cluster Ingestion) |
   +-------------+-------------+ +-------------+------------+ +-------------+------------+
                 |                            |                            |
                 +----------------------------+----------------------------+
                                              |
                                              v
                               +-----------------------------+
                               |        Service Layer        |
                               | (Business Logic & MapStruct)|
                               +--------------+--------------+
                                              |
                                              v
                               +-----------------------------+
                               |      Ehcache 3 / JCache     |
                               | (Ref Data Caching & Sched.) |
                               +--------------+--------------+
                                              |
                                              v
                               +-----------------------------+
                               |     Spring Data JPA Repos   |
                               | (Criteria API Specifications|
                               +--------------+--------------+
                                              |
                                              v
                               +-----------------------------+
                               |        MySQL Database       |
                               |  (Soft-Delete & Audit DDL)  |
                               +-----------------------------+
```

---

## 🔐 Security & Role Matrix

| Endpoint Area | HTTP Methods | Permitted Roles | Description |
| :--- | :--- | :--- | :--- |
| `/employees/**` | `GET` | `EMPLOYEE`, `MANAGER`, `ADMIN` | Search, view details, export records |
| `/employees/**` | `POST`, `PUT`, `DELETE` | `MANAGER`, `ADMIN` | Create, update, soft-delete employees |
| `/departments/**` | `GET` | `EMPLOYEE`, `MANAGER`, `ADMIN` | List and search departments |
| `/departments/**` | `POST`, `PUT`, `DELETE` | `ADMIN` | Department master maintenance |
| `/titles/**` | `GET` | `EMPLOYEE`, `MANAGER`, `ADMIN` | List job titles |
| `/titles/**` | `POST`, `DELETE` | `ADMIN` | Title master maintenance |
| `/addresses/**` | `GET` | `EMPLOYEE`, `MANAGER`, `ADMIN` | View employee addresses |
| `/addresses/**` | `POST`, `PUT`, `DELETE` | `MANAGER`, `ADMIN` | Address management |
| `/*/batchupload` | `POST` | `MANAGER`, `ADMIN` | Submit async bulk uploads (JSON/CSV/XLSX) |
| `/*/batchupload/**`| `GET` | `EMPLOYEE`, `MANAGER`, `ADMIN` | Check batch job progress and errors |
| `/admin/cache/**` | `DELETE` | `ADMIN` | Manual cache eviction |
| `/solr/**` | `POST` | `ADMIN` | Trigger external Solr user sync |

> **Default Seeded Admin:** Username: `arvind` | Password: `admin123`

---

## 📡 REST API Reference

### Department Management
- `POST /departments` — Create a department
- `GET /departments` — Search departments (filters: `deptCode`, `countryCode`, `departmentName`, pagination)
- `GET /departments/{deptCode}/{countryCode}` — Get department details (Cached)
- `PUT /departments/{deptCode}/{countryCode}` — Update department
- `DELETE /departments/{deptCode}/{countryCode}` — Soft delete department

### Title Management
- `POST /titles` — Create a job title
- `GET /titles` — Search titles (filters: `deptCode`, `countryCode`, `userTitle`)
- `GET /titles/{deptCode}/{countryCode}/{userTitle}` — Get title details (Cached)
- `DELETE /titles/{deptCode}/{countryCode}/{userTitle}` — Soft delete title

### Employee Management
- `POST /employees` — Create employee with credentials and address
- `GET /employees/{userId}` — Get employee profile
- `GET /employees/{userId}/title` — Get employee title details
- `PUT /employees/{userId}` — Update employee profile
- `DELETE /employees/{userId}` — Soft delete employee
- `GET /employees/search` — Dynamic multi-criteria search (Criteria API)
- `GET /employees/export?format=csv|xlsx` — Stream filtered employee dataset

### Address Management
- `POST /addresses` — Create address for employee
- `GET /addresses/{addressId}` — Get address by ID
- `GET /addresses/search` — Search addresses by employee, city, state, country
- `PUT /addresses/{addressId}` — Update address
- `DELETE /addresses/{addressId}` — Soft delete address

### Asynchronous Batch Uploads
- `POST /employees/batchupload` — Upload employee file (`.json`, `.csv`, `.xlsx`)
- `GET /employees/batchupload/{jobId}` — Get employee batch job status
- `POST /departments/batchupload` — Upload department file
- `GET /departments/batchupload/{jobId}` — Get department batch job status
- `POST /titles/batchupload` — Upload title file
- `GET /titles/batchupload/{jobId}` — Get title batch job status

### Cache & External Ingestion
- `DELETE /admin/cache/{cacheName}` — Evict specific cache (`departmentByCode` / `titleByKey`)
- `DELETE /admin/cache` — Evict all caches
- `POST /solr/sync-users` — Trigger live WebClient synchronization from Solr QA cluster

---

## 🚀 Getting Started

### Prerequisites
- **Java Development Kit (JDK):** Version 21
- **Build Tool:** Maven 3.8+ (or included `./mvnw`)
- **Database:** MySQL 8.x

### Database Configuration
Ensure MySQL is running and create the schema:
```sql
CREATE DATABASE employeedb;
```

Update [application.properties](file:///c:/Users/arkaleru/OneDrive%20-%20Copart,%20Inc/Desktop/employeeManagement/employeemanagement/src/main/resources/application.properties) if necessary:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/employeedb
spring.datasource.username=root
spring.datasource.password=your_password
```

### Build & Run
From the `employeemanagement` directory:
```bash
# Build the project
./mvnw clean package

# Run the application
./mvnw spring-boot:run
```

The application will start on `http://localhost:8080`.

---

## 🧪 Testing & Verification

Run the automated test suite covering AOP aspects, interceptors, services, and repository layers:
```bash
./mvnw test
```

---

## 📊 Observability & Actuator

Spring Boot Actuator endpoints are exposed for monitoring:
- **Health Check:** `GET /actuator/health`
- **Application Metrics:** `GET /actuator/metrics`
- **Cache Statistics:** `GET /actuator/caches`
- **URL Mappings:** `GET /actuator/mappings`
