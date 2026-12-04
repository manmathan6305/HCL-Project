package com.hcl.vms.core.app;

import com.hcl.vms.core.model.BaseEntity;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.LocalDateTime;

/**
 * Immutable gate entry/exit scan log entry (FR5) and overstay alert model (FR6).
 */
public class GateEventRecord extends BaseEntity {

    public enum EventKind {
        ENTRY,
        EXIT,
        OVERSTAY_ALERT
    }

    private final long visitId;
    private final long visitorId;
    private final EventKind kind;
    private final long actorUserId;
    private final LocalDateTime occurredAt;
    private final String details;

    public GateEventRecord(
            long id,
            long visitId,
            long visitorId,
            EventKind kind,
            long actorUserId,
            LocalDateTime occurredAt,
            String details) {
        super(id, "eventId", occurredAt);
        this.visitId = ValidationSupport.requirePositiveId(visitId, "visitId");
        this.visitorId = ValidationSupport.requirePositiveId(visitorId, "visitorId");
        this.kind = ValidationSupport.requireNonNullValue(kind, "kind");
        this.actorUserId = ValidationSupport.requirePositiveId(actorUserId, "actorUserId");
        this.occurredAt = ValidationSupport.requireNonNullValue(occurredAt, "occurredAt");
        this.details = ValidationSupport.requireNonBlank(details, "details", 250);
    }

    public long getVisitId() {
        return visitId;
    }

    public long getVisitorId() {
        return visitorId;
    }

    public EventKind getKind() {
        return kind;
    }

    public long getActorUserId() {
        return actorUserId;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public String getDetails() {
        return details;
    }

    @Override
    public String entitySummary() {
        return "GateEvent#" + getId() + " [" + kind + "] visitId=" + visitId + " at " + occurredAt + " - " + details;
    }
}
