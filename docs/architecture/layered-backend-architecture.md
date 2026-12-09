# Layered Spring Boot Backend Architecture (Day 13)

## 1. Four-Layer Service Pattern

Every microservice (`auth-service`, `visitor-service`, `gate-service`) follows a strict **4-layer Spring Boot architecture** with unidirectional dependencies:

```text
HTTP Request (JSON + JWT)
        │
        ▼
┌────────────────────────────────────────────────────────┐
│ 1. Controller Layer (com.hcl.vms.*.controller)         │
│    - @RestController, @RequestMapping("/api/v1/...")   │
│    - Bean Validation (@Valid), HTTP status mapping     │
│    - Role guards (@PreAuthorize), ZERO business logic  │
└───────────────────────────┬────────────────────────────┘
                            │ DTO Records (Request/Response)
                            ▼
┌────────────────────────────────────────────────────────┐
│ 2. Service Layer (com.hcl.vms.*.service)               │
│    - Interface + @Service Implementation               │
│    - Constructor Dependency Injection                  │
│    - @Transactional boundaries, Strategy/Factory calls │
│    - Throws domain exceptions (FR3 blacklist, IDOR)    │
└───────────────────────────┬────────────────────────────┘
                            │ JPA Entities
                            ▼
┌────────────────────────────────────────────────────────┐
│ 3. Repository Layer (com.hcl.vms.*.repository)         │
│    - Spring Data JpaRepository<Entity, Long>           │
│    - Indexed lookups & JPQL projections                │
└───────────────────────────┬────────────────────────────┘
                            │ JDBC / Hibernate + Flyway
                            ▼
┌────────────────────────────────────────────────────────┐
│ 4. Database Layer (MySQL 8 / H2 MODE=MySQL in tests)   │
│    - Bounded schema per service                        │
│    - Flyway V1/V2 migrations, FK & CHECK constraints   │
└────────────────────────────────────────────────────────┘
```

## 2. Spring Profiles Strategy

| Profile | Purpose | Datasource | Flyway |
|---------|---------|------------|--------|
| *(default / `mysql`)* | Production / MySQL 8.0 | `jdbc:mysql://${MYSQL_HOST:localhost}:${MYSQL_PORT:3306}/...` | Enabled (`validate` DDL) |
| `local` | Local developer workstation | File/in-memory H2 `MODE=MySQL` or local MySQL via `.env` | Enabled (`validate` DDL) |
| `test` | Automated JUnit/MockMvc/Integration tests | In-memory H2 `MODE=MySQL` (or Testcontainers MySQL) | Enabled (`validate` DDL) |
| `docker` | Containerized Compose / Kubernetes runtime | Docker network MySQL (`mysql:3306`) | Enabled (`validate` DDL) |

## 3. Clean Separation Rules

- **No Entity Leakage:** Controllers accept and return immutable Java `record` DTOs, never raw JPA `@Entity` classes.
- **No PII in Logs (NFR-P4):** Government IDs are masked in summaries; passwords, secrets, and raw tokens are never logged.
- **Constructor Injection Only:** All `@Service` and `@RestController` beans use final fields injected via constructors for immutability and easy Mockito testing.
