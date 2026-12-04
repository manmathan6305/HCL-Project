# Phase 1 Assessment — Core Java Foundation (Milestone 1, Day 7)

**Module:** `vms-core`  
**Milestone Tag:** `v1.0-core-java`  
**Verification Command:** `mvn -o clean test`

---

## Core Java Evaluation Rubric Mapping (Phase 1 Criteria)

| Criterion | Marks | Primary Implementation Files | Verified Concepts & Evidence |
|-----------|------:|------------------------------|------------------------------|
| **1. OOP Design** | 15 | `User.java`, `Visitor.java`, `Visit.java`, `Constants.java`, `ValidationSupport.java` | Private fields, `this(...)` constructor chaining, controlled mutators, SRP packages (`constant`, `enums`, `model`, `util`), masked PII (`getMaskedGovernmentId()`). |
| **2. Inheritance & Polymorphism** | 15 | `BaseEntity.java`, `Identifiable.java`, `RolePrincipal.java`, `AdminUser.java`, `SecurityOfficer.java`, `HostEmployee.java`, `VisitorAccount.java`, `ApprovalPolicy.java`, `AbstractApprovalPolicy.java`, `PreRegisteredApprovalPolicy.java`, `WalkInApprovalPolicy.java` | Abstract classes & interfaces, `super(...)` inheritance, polymorphic `entitySummary()` / `getAllowedOperationsSummary()`, overloaded `canOperateGate` & `evaluate`, Strategy + Template Method patterns. |
| **3. Exception Handling** | 15 | `VmsCheckedException.java`, `BlacklistedVisitorException.java`, `InvalidVisitRequestException.java`, `VisitorImportException.java`, `VmsRuntimeException.java`, `ResourceNotFoundException.java`, `UnauthorizedOperationException.java`, `InvalidPassException.java`, `GateAuditSession.java`, `VisitorBatchReader.java`, `VisitIntakeCoordinator.java` | Checked & unchecked exceptions with error codes and cause chaining, clean `throws` propagation, `try-with-resources` (`AutoCloseable` + `BufferedReader`), zero swallowed exceptions. |
| **4. Collections Framework** | 15 | `Visit.java` (`Comparable`), `VisitComparators.java`, `GateQueueManager.java`, `VisitorVisitDirectory.java` | `List`, `Set` (`HashSet`), `Queue` (`ArrayDeque`), `HashMap` ($O(1)$ lookup) vs `TreeMap` (chronological date index), `Comparable` & `Comparator`, safe `Iterator.remove()`. |
| **5. Generics** | 10 | `CrudRepository.java`, `InMemoryRepository.java`, `GenericCollections.java` | Bounded type parameters (`<T extends BaseEntity, ID extends Comparable<ID>>`), PECS wildcards (`Iterable<? extends T>`, `Collection<? super T>`), reusable generic utility methods. |
| **6. Language Fundamentals** | 10 | `VisitStatus.java`, `Visit.java`, `CoreVisitorManagementEngine.java` | Java 21 `switch` expressions, `long -> int` clamped narrowing cast, boundary checks on visit windows & 30-day retention, full FR1–FR8 console workflow execution. |
| **7. Code Quality & Memory** | 10 | `Constants.java`, `VisitorIdRetentionBuffer.java`, `heap-stack-memory-notes.md` | Zero magic numbers, shared validation helpers, heap vs stack trace, bounded `LinkedHashMap` + NFR-P1 30-day `byte[]` payload wiping to prevent memory leaks. |
| **8. Git & Maven Hygiene** | 5 | `pom.xml`, `vms-core/pom.xml`, `.gitignore`, `PROJECT-PROGRESS.md` | Multi-module Maven build, JUnit 5 verification, day-by-day prescribed commits on `main`, zero secrets committed, `v1.0-core-java` milestone tag. |
| **9. AI Review** | 5 | Scheduled for Day 18 / Day 26 / Day 34 | To be completed with Copilot review & `AI-USAGE.md` in Phases 3, 4, and 6. |

---

## Functional Requirements Coverage (Business-Logic Level, FR1–FR8)

- **FR1:** `CoreVisitorManagementEngine.preRegisterVisit(...)`
- **FR2:** `CoreVisitorManagementEngine.registerWalkInVisit(...)` + host approval
- **FR3:** `CoreVisitorManagementEngine.approveVisitAndIssuePass(...)` + `GateQueueManager.isBlacklisted(...)` + `BlacklistedVisitorException`
- **FR4:** `CoreVisitorManagementEngine.approveVisitAndIssuePass(...)` -> HMAC-SHA256 `SignedVisitorPass`
- **FR5:** `CoreVisitorManagementEngine.scanGatePass(...)` (signature, window, blacklist, duplicate entry, exit-before-entry checks)
- **FR6:** `CoreVisitorManagementEngine.detectOverstayAlerts(...)`
- **FR7:** `CoreVisitorManagementEngine.addBlacklistEntry(...)` / `removeBlacklistEntry(...)` (`ADMIN` only)
- **FR8:** `CoreVisitorManagementEngine.generateVisitReport(...)` (`ADMIN` only)
