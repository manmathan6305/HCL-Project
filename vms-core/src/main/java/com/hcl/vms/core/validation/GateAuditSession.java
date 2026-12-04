package com.hcl.vms.core.validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Custom {@link AutoCloseable} audit session demonstrating deterministic resource cleanup
 * via {@code try-with-resources} even when business exceptions are thrown.
 */
public class GateAuditSession implements AutoCloseable {

    private final List<String> recordedEvents;
    private boolean closed;

    public GateAuditSession() {
        this(new ArrayList<>());
    }

    public GateAuditSession(List<String> backingSink) {
        this.recordedEvents = backingSink;
        this.closed = false;
        this.recordedEvents.add("AUDIT_SESSION_OPENED");
    }

    public void recordEvent(String event) {
        if (closed) {
            throw new IllegalStateException("Cannot record event on closed GateAuditSession");
        }
        recordedEvents.add(event);
    }

    public boolean isClosed() {
        return closed;
    }

    public List<String> getRecordedEvents() {
        return Collections.unmodifiableList(recordedEvents);
    }

    @Override
    public void close() {
        if (!closed) {
            recordedEvents.add("AUDIT_SESSION_CLOSED");
            closed = true;
        }
    }
}
