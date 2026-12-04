package com.hcl.vms.core.model;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Represents a scheduled or walk-in visit request linking a {@link Visitor} to a Host {@link User}.
 *
 * <p>Enforces time-window invariants, visit lifecycle state transitions, and overstay checks.
 */
public class Visit extends BaseEntity implements Comparable<Visit> {

    private final long visitorId;
    private final long hostUserId;
    private String purpose;
    private final VisitType visitType;
    private VisitStatus status;
    private LocalDateTime scheduledStart;
    private LocalDateTime scheduledEnd;
    private LocalDateTime checkedInAt;
    private LocalDateTime checkedOutAt;
    private final long createdByUserId;

    /**
     * Convenience constructor creating a new {@code PENDING} visit request.
     */
    public Visit(
            long id,
            long visitorId,
            long hostUserId,
            String purpose,
            VisitType visitType,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd,
            long createdByUserId) {
        this(
                id,
                visitorId,
                hostUserId,
                purpose,
                visitType,
                VisitStatus.PENDING,
                scheduledStart,
                scheduledEnd,
                null,
                null,
                createdByUserId,
                LocalDateTime.now());
    }

    /**
     * Full constructor with schedule and state invariants.
     */
    public Visit(
            long id,
            long visitorId,
            long hostUserId,
            String purpose,
            VisitType visitType,
            VisitStatus status,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd,
            LocalDateTime checkedInAt,
            LocalDateTime checkedOutAt,
            long createdByUserId,
            LocalDateTime createdAt) {
        super(id, "visitId", createdAt);
        this.visitorId = ValidationSupport.requirePositiveId(visitorId, "visitorId");
        this.hostUserId = ValidationSupport.requirePositiveId(hostUserId, "hostUserId");
        this.purpose = ValidationSupport.requireNonBlank(purpose, "purpose", Constants.MAX_PURPOSE_LENGTH);
        this.visitType = ValidationSupport.requireNonNullValue(visitType, "visitType");
        this.status = ValidationSupport.requireNonNullValue(status, "status");
        validateTimeWindow(scheduledStart, scheduledEnd);
        this.scheduledStart = scheduledStart;
        this.scheduledEnd = scheduledEnd;
        this.checkedInAt = checkedInAt;
        this.checkedOutAt = checkedOutAt;
        this.createdByUserId = ValidationSupport.requirePositiveId(createdByUserId, "createdByUserId");
    }

    private void validateTimeWindow(LocalDateTime start, LocalDateTime end) {
        ValidationSupport.requireNonNullValue(start, "scheduledStart");
        ValidationSupport.requireNonNullValue(end, "scheduledEnd");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("scheduledEnd must be strictly after scheduledStart");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < Constants.MIN_VISIT_DURATION_MINUTES) {
            throw new IllegalArgumentException(
                    "Visit window must be at least " + Constants.MIN_VISIT_DURATION_MINUTES + " minutes");
        }
        long maxMinutes = (long) Constants.MAX_VISIT_DURATION_HOURS * 60L;
        if (minutes > maxMinutes) {
            throw new IllegalArgumentException(
                    "Visit window must not exceed " + Constants.MAX_VISIT_DURATION_HOURS + " hours");
        }
    }

    public long getVisitorId() {
        return visitorId;
    }

    public long getHostUserId() {
        return hostUserId;
    }

    public String getPurpose() {
        return purpose;
    }

    public VisitType getVisitType() {
        return visitType;
    }

    public VisitStatus getStatus() {
        return status;
    }

    public LocalDateTime getScheduledStart() {
        return scheduledStart;
    }

    public LocalDateTime getScheduledEnd() {
        return scheduledEnd;
    }

    public LocalDateTime getCheckedInAt() {
        return checkedInAt;
    }

    public LocalDateTime getCheckedOutAt() {
        return checkedOutAt;
    }

    public long getCreatedByUserId() {
        return createdByUserId;
    }

    public long getDurationMinutes() {
        return Duration.between(scheduledStart, scheduledEnd).toMinutes();
    }

    /**
     * Calculates how much of the scheduled visit window has elapsed as an integer percentage (0-100).
     *
     * <p>Demonstrates safe {@code long -> int} narrowing casting with boundary clamping.
     */
    public int calculateWindowProgressPercent(LocalDateTime referenceTime) {
        ValidationSupport.requireNonNullValue(referenceTime, "referenceTime");
        if (!referenceTime.isAfter(scheduledStart)) {
            return 0;
        }
        if (!referenceTime.isBefore(scheduledEnd)) {
            return 100;
        }
        long totalMinutes = getDurationMinutes();
        long elapsedMinutes = Duration.between(scheduledStart, referenceTime).toMinutes();
        long rawPercent = (elapsedMinutes * 100L) / totalMinutes;
        return (int) Math.min(100L, Math.max(0L, rawPercent));
    }

    public boolean isWithinWindow(LocalDateTime referenceTime) {
        ValidationSupport.requireNonNullValue(referenceTime, "referenceTime");
        return !referenceTime.isBefore(scheduledStart) && !referenceTime.isAfter(scheduledEnd);
    }

    /**
     * FR6: A visit is overdue when the visitor is still CHECKED_IN after scheduledEnd.
     */
    public boolean isOverdue(LocalDateTime referenceTime) {
        ValidationSupport.requireNonNullValue(referenceTime, "referenceTime");
        return status == VisitStatus.CHECKED_IN && referenceTime.isAfter(scheduledEnd);
    }

    public void reschedule(LocalDateTime newStart, LocalDateTime newEnd) {
        if (status != VisitStatus.PENDING) {
            throw new IllegalStateException("Only PENDING visits can be rescheduled; current status: " + status);
        }
        validateTimeWindow(newStart, newEnd);
        this.scheduledStart = newStart;
        this.scheduledEnd = newEnd;
        markUpdated();
    }

    public void approve() {
        transitionTo(VisitStatus.APPROVED);
    }

    public void reject() {
        transitionTo(VisitStatus.REJECTED);
    }

    public void cancel() {
        transitionTo(VisitStatus.CANCELLED);
    }

    public void checkIn(LocalDateTime entryTime) {
        ValidationSupport.requireNonNullValue(entryTime, "entryTime");
        if (!isWithinWindow(entryTime)) {
            throw new IllegalStateException("Cannot check in outside the approved visit window");
        }
        transitionTo(VisitStatus.CHECKED_IN);
        this.checkedInAt = entryTime;
    }

    public void checkOut(LocalDateTime exitTime) {
        ValidationSupport.requireNonNullValue(exitTime, "exitTime");
        if (checkedInAt != null && exitTime.isBefore(checkedInAt)) {
            throw new IllegalArgumentException("exitTime cannot precede checkedInAt");
        }
        transitionTo(VisitStatus.CHECKED_OUT);
        this.checkedOutAt = exitTime;
    }

    public boolean expireIfElapsed(LocalDateTime referenceTime) {
        ValidationSupport.requireNonNullValue(referenceTime, "referenceTime");
        if ((status == VisitStatus.PENDING || status == VisitStatus.APPROVED)
                && referenceTime.isAfter(scheduledEnd)) {
            this.status = VisitStatus.EXPIRED;
            markUpdated();
            return true;
        }
        return false;
    }

    private void transitionTo(VisitStatus nextStatus) {
        if (!status.canTransitionTo(nextStatus)) {
            throw new IllegalStateException(
                    "Invalid visit transition from " + status + " to " + nextStatus);
        }
        this.status = nextStatus;
        markUpdated();
    }

    @Override
    public int compareTo(Visit other) {
        ValidationSupport.requireNonNullValue(other, "other");
        int startComparison = this.scheduledStart.compareTo(other.scheduledStart);
        if (startComparison != 0) {
            return startComparison;
        }
        return Long.compare(this.getId(), other.getId());
    }

    @Override
    public String entitySummary() {
        return "Visit#" + getId() + " (" + visitType + ", status=" + status
                + ", visitorId=" + visitorId + ", hostUserId=" + hostUserId + ")";
    }

    @Override
    public boolean equals(Object o) {
        return super.equals(o);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    @Override
    public String toString() {
        return "Visit{id=" + getId()
                + ", visitorId=" + visitorId
                + ", hostUserId=" + hostUserId
                + ", type=" + visitType
                + ", status=" + status
                + ", scheduledStart=" + scheduledStart
                + ", scheduledEnd=" + scheduledEnd
                + '}';
    }
}
