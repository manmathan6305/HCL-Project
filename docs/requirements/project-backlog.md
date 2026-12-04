# Project Backlog — Visitor Management System (JFS-50)

## Summary
- **Project:** JFS-50 Visitor Management System
- **Schedule:** 40 Days (6 Phases, 7 Milestones)
- **Total Story Points:** 72 pts

---

## Phase 1: Core Java Foundation (Days 1–7 | Milestone 1)

| Backlog ID | Work Item | Linked Story | Story Points | Target Day | Priority | Status |
|------------|-----------|--------------|-------------:|------------|----------|--------|
| BL-01 | Repository inspection, architecture ADR, user stories FR1–FR8, DoD, backlog, Maven setup | Setup / All | 3 | Day 1 | High | IN_PROGRESS |
| BL-02 | Domain models (`Visitor`, `Visit`, `User`), constructors, encapsulation, `Constants` | US-01, US-02, US-10 | 3 | Day 2 | High | PLANNED |
| BL-03 | `BaseEntity`, role hierarchy, `ApprovalPolicy` Strategy, overriding & overloading | US-01, US-02 | 3 | Day 3 | High | PLANNED |
| BL-04 | Custom checked/unchecked exceptions, validation guards, try-with-resources | US-03, US-05 | 3 | Day 4 | High | PLANNED |
| BL-05 | Collections (`List`, `Set`, `Map`, `Queue`), `HashMap` vs `TreeMap`, `Comparable`/`Comparator` | US-05, US-08 | 3 | Day 5 | High | PLANNED |
| BL-06 | `CrudRepository<T, ID>`, `InMemoryRepository`, bounded generics, wildcards, heap/stack analysis | Foundation | 3 | Day 6 | High | PLANNED |
| BL-07 | Core Java console runner demonstrating FR1–FR8, rubric review, tag `v1.0-core-java` | US-01..US-08 | 5 | Day 7 | High | PLANNED |

## Phase 2: Modern Java & MySQL (Days 8–12 | Milestone 2)

| Backlog ID | Work Item | Linked Story | Story Points | Target Day | Priority | Status |
|------------|-----------|--------------|-------------:|------------|----------|--------|
| BL-08 | Lambdas, Streams/Collectors, `Optional`, `java.time`, records, switch, sealed types | US-04, US-08 | 3 | Day 8 | High | PLANNED |
| BL-09 | Complete ER diagram, `schema.sql`, all 10 normalized entities & constraints | Foundation | 3 | Day 9 | High | PLANNED |
| BL-10 | `queries.sql` CRUD, `JOIN`, `GROUP BY/HAVING`, reporting views, indexes | US-08 | 3 | Day 10 | High | PLANNED |
| BL-11 | Spring Data JPA entities, repositories, `@Transactional` rollback, Flyway & `seed.sql` | Foundation | 5 | Day 11 | High | PLANNED |
| BL-12 | Database assessment, SQL/report validation, transaction verification, tag `v2.0-database` | Milestone 2 | 2 | Day 12 | High | PLANNED |

## Phase 3: Spring Boot Backend (Days 13–19 | Milestone 3)

| Backlog ID | Work Item | Linked Story | Story Points | Target Day | Priority | Status |
|------------|-----------|--------------|-------------:|------------|----------|--------|
| BL-13 | Layered Spring Boot architecture, profiles, API contracts | Foundation | 3 | Day 13 | High | PLANNED |
| BL-14 | Visitor registration, visit management, host approval/rejection, PATCH & DTOs | US-01, US-02, US-10 | 5 | Day 14 | High | PLANNED |
| BL-15 | Bean Validation, `@RestControllerAdvice`, business validators, OpenAPI/Swagger | US-01..US-03 | 3 | Day 15 | High | PLANNED |
| BL-16 | `auth-service`: registration, login, BCrypt, JWT, refresh/logout, 4-role RBAC | US-09 | 8 | Day 16 | High | PLANNED |
| BL-17 | JUnit 5, Mockito, MockMvc, Testcontainers MySQL integration tests | Quality | 5 | Day 17 | High | PLANNED |
| BL-18 | SOLID refactor, Strategy/Factory/Builder, Checkstyle, JaCoCo >=70%, AI flaw in `AI-USAGE.md` | Quality | 5 | Day 18 | Medium | PLANNED |
| BL-19 | Complete `auth-service`, `visitor-service`, `gate-service` APIs, QR/blacklist, Actuator, tag `v3.0-backend` | US-03..US-08 | 8 | Day 19 | High | PLANNED |

## Phase 4: Frontend Development (Days 20–26 | Milestone 4)

| Backlog ID | Work Item | Linked Story | Story Points | Target Day | Priority | Status |
|------------|-----------|--------------|-------------:|------------|----------|--------|
| BL-20 | React + TypeScript + Vite setup, ESLint/Prettier, responsive login & shell layouts | Foundation | 3 | Day 20 | High | PLANNED |
| BL-21 | Typed API models, reusable components, React Router, role-based protected routes | US-09 | 3 | Day 21 | High | PLANNED |
| BL-22 | Redux Toolkit auth & domain slices, UI theme/notification context, role navigation | US-09 | 3 | Day 22 | High | PLANNED |
| BL-23 | Axios JWT interceptors, login/register integration, loading/error/empty states | US-09 | 3 | Day 23 | High | PLANNED |
| BL-24 | Visitor & Host screens with React Hook Form + Zod | US-01, US-04, US-10 | 5 | Day 24 | High | PLANNED |
| BL-25 | Admin & Security dashboards (blacklist CRUD, QR scanner, logs, overstay alerts, reports) | US-02, US-05..US-08 | 8 | Day 25 | High | PLANNED |
| BL-26 | React Testing Library + Playwright E2E, responsive audit, AI frontend review, tag `v4.0-frontend` | Quality | 5 | Day 26 | High | PLANNED |

## Phase 5: Full-Stack & Microservices (Days 27–29 | Milestone 5)

| Backlog ID | Work Item | Linked Story | Story Points | Target Day | Priority | Status |
|------------|-----------|--------------|-------------:|------------|----------|--------|
| BL-27 | CORS, env API URLs, full FR1–FR8 E2E wiring, sequence diagram | US-01..US-08 | 5 | Day 27 | High | PLANNED |
| BL-28 | Eureka `discovery-server`, Spring Cloud `api-gateway`, OpenFeign + timeouts/fallbacks | US-12 | 8 | Day 28 | High | PLANNED |
| BL-29 | Full 4-role integration, duplicate/unauthorized scan tests, <300ms latency & 30-day ID purge verification | US-11, NFR-P1..P4 | 5 | Day 29 | High | PLANNED |

## Phase 6: DevOps, Security & Final Delivery (Days 30–40 | Milestones 6 & 7)

| Backlog ID | Work Item | Linked Story | Story Points | Target Day | Priority | Status |
|------------|-----------|--------------|-------------:|------------|----------|--------|
| BL-30 | Dockerfiles for frontend & services, MySQL, `docker-compose.yml` verification | US-12 | 5 | Day 30 | High | PLANNED |
| BL-31 | `Jenkinsfile` pipeline (build, test, quality stages) & CI documentation | US-12 | 3 | Day 31 | Medium | PLANNED |
| BL-32 | Kubernetes deployment/service YAML (`k8s/`), env config, `CLOUD.md` | US-12 | 3 | Day 32 | Medium | PLANNED |
| BL-33 | OWASP Top 10 review, JWT/RBAC/IDOR/QR signature audit, `SECURITY.md` | Security | 3 | Day 33 | High | PLANNED |
| BL-34 | Copilot code review, refactor, static analysis, `AI-USAGE.md` completion | Quality | 2 | Day 34 | Medium | PLANNED |
| BL-35 | Finalize `README.md`, ER/architecture diagrams, API docs, `PROJECT-PROGRESS.md` | Docs | 2 | Day 35 | Medium | PLANNED |
| BL-36 | Full functional & security regression across FR1–FR8 and all 4 roles | QA | 3 | Day 36 | High | PLANNED |
| BL-37 | Core Java 100-mark rubric evidence compilation & self-assessment | Rubric | 3 | Day 37 | High | PLANNED |
| BL-38 | Full Maven & frontend build, Docker Compose verify, tag `v5.0-release-candidate` | Release | 2 | Day 38 | High | PLANNED |
| BL-39 | 15-minute capstone presentation, live demo script & technical Q&A prep | Demo | 2 | Day 39 | Medium | PLANNED |
| BL-40 | Peer review fixes, `v5.0-capstone-final` tag, retrospective & closure | Closure | 2 | Day 40 | High | PLANNED |
