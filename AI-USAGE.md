# AI Usage & Code Review Log — Visitor Management System (JFS-50)

This log documents AI / Copilot-assisted prompts, accepted and rejected code suggestions, genuine flaws uncovered during human/AI review, and verified fixes across the project.

---

## 1. Prompts & Decisions Summary

| Area | Prompt / Assistance Goal | Outcome | Decision |
|---|---|---|---|
| Overlap Validation | Generate overlapping visit conflict validation in `VisitBusinessValidator` | Initial draft streamed `visitRepository.findAllWithDetails()` in Java | **Rejected & Replaced** (Flaw #1 below) |
| Visit Creation & Audit Actor | Wire `WalkInVisitRequest` and `VisitorSelfVisitRequest` user IDs into `VisitEntity` & `ApprovalEntity` | Initial draft stored raw client DTO IDs (`securityUserId`, `creatorUserId`, `approverUserId`) directly | **Rejected & Replaced** (Flaw #2 below) |
| Pass Generation | Model signed QR passes (`NFR-P2`) with Builder + Factory patterns | Immutable `VisitorPass.Builder` + HMAC-SHA256 `PassFactory` using `MessageDigest.isEqual` | **Accepted & Tested** (`VisitorPassAndFactoryTest`) |
| Approval Rules | Separate `PRE_REGISTERED` and `WALK_IN` approval logic under OCP | `VisitApprovalStrategy` interface + `VisitApprovalStrategyResolver` (`EnumMap`) | **Accepted & Tested** (`VisitBusinessValidatorAndStrategyTest`) |
| Web Slice Tests | Generate `@WebMvcTest` slices for JWT-protected controllers | Added `@Import` security config + `@EnableConfigurationProperties(VisitorJwtProperties.class)` | **Accepted with Fix** (required config-properties binding in `@WebMvcTest`) |

---

## 2. Genuine AI-Generated Flaw #1 — Full-Table Heap Scan in Overlap Check

### Original Flawed Code (`VisitBusinessValidator.java`, pre-Day 18)
```java
public void validateNoOverlappingActiveVisit(
        Long visitorId,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd,
        Long excludeVisitId) throws InvalidVisitRequestException {
    boolean hasOverlap = visitRepository.findAllWithDetails().stream()
            .filter(v -> v.getVisitor().getId().equals(visitorId))
            .filter(v -> excludeVisitId == null || !v.getId().equals(excludeVisitId))
            .filter(v -> ACTIVE_CONFLICT_STATUSES.contains(v.getStatus()))
            .anyMatch(existing -> overlaps(existing, scheduledStart, scheduledEnd));

    if (hasOverlap) {
        throw new InvalidVisitRequestException(
                "Visitor #" + visitorId + " already has an overlapping active visit in this window");
    }
}
```

### Why It Was Flawed
1. **Unbounded O(N) Table Scan & Heap Spike:** `findAllWithDetails()` runs `SELECT v FROM VisitEntity v JOIN FETCH v.visitor JOIN FETCH v.host` with no `WHERE` clause, pulling every historical `VisitEntity`, `VisitorEntity`, and `HostEntity` in the database into JVM memory on every pre-registration, walk-in, self-request, or reschedule.
2. **Wasted Network & DB I/O:** Checking a boolean conflict for a single visitor does not need hydrated `VisitorEntity`/`HostEntity` graphs or historical `CHECKED_OUT`/`CANCELLED`/`REJECTED` visits.
3. **Latency Impact:** As visit volume grows, gate check-in / walk-in registration latency grows linearly and threatens `NFR-P3` (< 300 ms).

### Corrected Implementation (`VisitRepository.java` & `VisitBusinessValidator.java`)
Added an indexed predicate query in `VisitRepository`:
```java
@Query("""
        SELECT COUNT(v) > 0 FROM VisitEntity v
        WHERE v.visitor.id = :visitorId
          AND (:excludeVisitId IS NULL OR v.id <> :excludeVisitId)
          AND v.status IN :activeStatuses
          AND v.scheduledStart < :scheduledEnd
          AND :scheduledStart < v.scheduledEnd
        """)
boolean existsOverlappingActiveVisit(
        @Param("visitorId") Long visitorId,
        @Param("activeStatuses") Collection<VisitStatus> activeStatuses,
        @Param("scheduledStart") LocalDateTime scheduledStart,
        @Param("scheduledEnd") LocalDateTime scheduledEnd,
        @Param("excludeVisitId") Long excludeVisitId);
```
Updated `VisitBusinessValidator.validateNoOverlappingActiveVisit` to call `visitRepository.existsOverlappingActiveVisit(...)` directly, avoiding entity hydration and scanning only matching visitor rows.

---

## 3. Genuine AI-Generated Flaw #2 — Client-Supplied Actor Spoofing / IDOR Side Effect

### Original Flawed Code (`VisitManagementServiceImpl.java`, pre-Day 18)
```java
// registerWalkInVisit:
return createVisit(request.visitorId(), host, request.securityUserId(), ...);

// submitVisitorRequest:
return createVisit(request.visitorId(), host, request.creatorUserId(), ...);

// recordDecision:
approval.setApproverUserId(request.approverUserId());
```

### Why It Was Flawed
- Trusting `securityUserId`, `creatorUserId`, or `approverUserId` directly from the JSON request body allows an authenticated non-admin caller (e.g., `VISITOR` #44) to submit `creatorUserId = 1` and forge audit attribution in `visit.created_by_user_id` or `approval.approver_user_id`, or lock themselves out of subsequent IDOR ownership checks (`isVisibleToUser` compares `visit.getCreatedByUserId()` against `caller.userId()`).

### Corrected Implementation (`VisitManagementServiceImpl.java`)
Added `resolveActorUserId(Long fallbackUserId)`:
```java
private Long resolveActorUserId(Long fallbackUserId) {
    return currentAuthenticatedUser()
            .filter(caller -> caller.role() != UserRole.ADMIN)
            .map(VmsAuthenticatedUser::userId)
            .orElse(fallbackUserId);
}
```
Non-admin JWT callers (`HOST`, `SECURITY`, `VISITOR`) are now always attributed to their cryptographically verified `VmsAuthenticatedUser.userId()`, while `ADMIN` delegation still works cleanly.

---

## 4. Verification Tests & Static Quality Gates
- **Unit Verification:**
  - `VisitBusinessValidatorAndStrategyTest.shouldUseTargetedRepositoryOverlapQueryInsteadOfLoadingAllVisits` verifies `existsOverlappingActiveVisit(...)` is called and `findAllWithDetails()` is `never()` invoked.
  - `VisitBusinessValidatorAndStrategyTest.shouldBindCreatedByUserToAuthenticatedNonAdminJwtCaller` verifies a spoofed `creatorUserId = 999` is overridden by JWT caller ID `44`.
  - `VisitorPassAndFactoryTest` verifies Builder invariants, HMAC-SHA256 pass signing, time bounds, and tamper detection.
- **Automated Quality Gates (`pom.xml`):**
  - `maven-checkstyle-plugin` (`checkstyle.xml`) enforcing formatting, imports, naming, braces, and complexity hygiene — **0 violations** across all modules (`mvn -o clean verify`).
  - `jacoco-maven-plugin` enforcing minimum `70%` (`0.70`) service-layer line coverage during `mvn verify`:
    - `vms-persistence` service package: **100.0%** (`37/37` lines)
    - `auth-service` service package: **99.1%** (`106/107` lines; module total `92.0%`)
    - `visitor-service` service packages: **97.9%** (`233/238` lines; module total `91.9%`)
    - `vms-core` total line coverage: **84.0%** (`972/1157` lines)
  - `sonar-project.properties` configured for SonarQube multi-module analysis (note: local `sonar-scanner` CLI is not installed on host, so SonarQube server upload is deferred to CI/local scanner setup).
