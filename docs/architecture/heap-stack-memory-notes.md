# Heap vs. Stack & Memory Management Notes (Day 6)

## 1. Stack vs. Heap Traced on a Project Method

Consider calling `InMemoryRepository.save(visit)` from `VisitIntakeCoordinator.submitAndEvaluate(...)`:

```java
Visit visit = new Visit(101L, 10L, 3L, "Architecture Review",
        VisitType.PRE_REGISTERED, start, end, 3L);
visitRepository.save(visit);
```

### What Lives on the **JVM Stack** (Thread-Private, LIFO Frames)
- A new stack frame is pushed when `submitAndEvaluate(...)` starts, holding local variables:
  - `referenceTime` (object reference pointing to a `LocalDateTime` on the heap)
  - `audit` (local reference to `GateAuditSession`)
  - `decision` (local reference to `ApprovalDecision`)
- When `visitRepository.save(visit)` is called, a new stack frame is pushed holding:
  - `this` (reference to the `InMemoryRepository` instance on the heap)
  - `entity` (copy of the reference pointing to the `Visit` object on the heap)
  - `id` (reference to the `Long` key extracted by `idExtractor`)
- Primitive locals inside methods (e.g., `long totalMinutes`, `int purged = 0`) live **directly inside the stack frame** and are popped immediately when the method returns.

### What Lives on the **JVM Heap** (Shared Across Threads, Garbage-Collected)
- The `Visit` object (`id`, `purpose`, `status`, timestamps), `Visitor` object, `GateAuditSession` object, `LinkedHashMap` storage inside `InMemoryRepository`, and `byte[]` ID image arrays inside `VisitorIdRetentionBuffer`.
- Even after `submitAndEvaluate(...)` returns and its stack frame is popped, the `Visit` object stays alive on the heap **because `InMemoryRepository.store` holds a strong reference to it**.

---

## 2. Memory Pitfall Identified & Corrected

### The Pitfall (Before)
If visitor government ID scan images (`byte[]`) are stored in an unbounded `HashMap<Long, byte[]>` or a `static List<byte[]>` without eviction or retention expiry:
- Strong references remain reachable from the root/repository forever.
- Garbage collection **cannot** reclaim old ID images, causing monotonic heap growth and eventual `OutOfMemoryError` under sustained walk-in traffic.

### The Correction (After — `VisitorIdRetentionBuffer`)
Implemented in [VisitorIdRetentionBuffer.java](file:///c:/Program%20Files/Java/jdk-21/bin/hcl/Vister%20Management%20System/vms-core/src/main/java/com/hcl/vms/core/memory/VisitorIdRetentionBuffer.java):
1. **Bounded Capacity (`removeEldestEntry`):** Caps active in-memory entries so sudden bursts cannot grow unboundedly.
2. **30-Day Retention Purge (`NFR-P1`):** `purgeExpiredImages(LocalDateTime)` removes entries older than `Constants.ID_IMAGE_RETENTION_DAYS` (30 days) via `Iterator.remove()`.
3. **Reference Clearing & Zeroing:** `wipePayload()` overwrites and nulls `payload` so both sensitive bytes and heap `byte[]` references are released for GC immediately.
