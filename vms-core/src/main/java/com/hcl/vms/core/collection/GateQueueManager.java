package com.hcl.vms.core.collection;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Queue;
import java.util.Set;

/**
 * Manages the walk-in reception {@link Queue} (FIFO) and active blacklist identifier {@link Set} (O(1) lookup).
 *
 * <p>Demonstrates safe removal during iteration using {@link Iterator#remove()}.
 */
public class GateQueueManager {

    private final Queue<Visit> walkInQueue = new ArrayDeque<>();
    private final Set<String> blacklistedIdentifiers = new HashSet<>();

    public void enqueueWalkIn(Visit walkInVisit) {
        ValidationSupport.requireNonNullValue(walkInVisit, "walkInVisit");
        if (walkInVisit.getStatus() != VisitStatus.PENDING) {
            throw new IllegalStateException("Only PENDING walk-ins can enter the approval queue");
        }
        walkInQueue.offer(walkInVisit);
    }

    public Visit peekNextWalkIn() {
        return walkInQueue.peek();
    }

    public Visit pollNextWalkIn() {
        return walkInQueue.poll();
    }

    public int queueSize() {
        return walkInQueue.size();
    }

    /**
     * Safely removes elapsed or non-pending entries from the queue using {@link Iterator#remove()}.
     */
    public int purgeStaleQueueEntriesSafely(LocalDateTime referenceTime) {
        ValidationSupport.requireNonNullValue(referenceTime, "referenceTime");
        int removedCount = 0;
        Iterator<Visit> iterator = walkInQueue.iterator();
        while (iterator.hasNext()) {
            Visit queued = iterator.next();
            if (queued.expireIfElapsed(referenceTime) || queued.getStatus() != VisitStatus.PENDING) {
                iterator.remove();
                removedCount++;
            }
        }
        return removedCount;
    }

    public boolean addBlacklistIdentifier(String identifier) {
        String normalized = normalizeIdentifier(identifier);
        return blacklistedIdentifiers.add(normalized);
    }

    public boolean removeBlacklistIdentifier(String identifier) {
        String normalized = normalizeIdentifier(identifier);
        return blacklistedIdentifiers.remove(normalized);
    }

    public boolean isBlacklisted(Visitor visitor) {
        ValidationSupport.requireNonNullValue(visitor, "visitor");
        return visitor.isBlacklisted()
                || blacklistedIdentifiers.contains(normalizeIdentifier(visitor.getEmail()))
                || blacklistedIdentifiers.contains(normalizeIdentifier(visitor.getPhone()))
                || blacklistedIdentifiers.contains(normalizeIdentifier(visitor.getGovernmentIdNumber()));
    }

    public Set<String> getBlacklistedIdentifiersSnapshot() {
        return Collections.unmodifiableSet(new HashSet<>(blacklistedIdentifiers));
    }

    private String normalizeIdentifier(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Blacklist identifier must not be blank");
        }
        return raw.trim().toLowerCase();
    }
}
