package com.hcl.vms.core.modern;

import com.hcl.vms.core.app.GateEventRecord;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Sealed outcome model for gate QR verification (FR5, FR6) enabling exhaustive
 * Java 21 pattern-matching {@code switch} expressions.
 */
public sealed interface GateScanOutcome
        permits GateScanOutcome.AccessGranted,
                GateScanOutcome.AccessDenied,
                GateScanOutcome.OverstayFlagged {

    enum DenyReason {
        EXPIRED,
        REVOKED,
        INVALID_SIGNATURE,
        BLACKLISTED,
        DUPLICATE_ENTRY,
        EXIT_BEFORE_ENTRY,
        NOT_FOUND
    }

    record AccessGranted(
            long visitId,
            long visitorId,
            String passCode,
            GateEventRecord.EventKind action,
            Instant scannedAt,
            long latencyMs) implements GateScanOutcome {

        public AccessGranted {
            Objects.requireNonNull(passCode, "passCode must not be null");
            Objects.requireNonNull(action, "action must not be null");
            Objects.requireNonNull(scannedAt, "scannedAt must not be null");
            if (latencyMs < 0) {
                throw new IllegalArgumentException("latencyMs must be non-negative");
            }
        }
    }

    record AccessDenied(
            String passCode,
            DenyReason denyReason,
            String message,
            Instant scannedAt) implements GateScanOutcome {

        public AccessDenied {
            Objects.requireNonNull(denyReason, "denyReason must not be null");
            Objects.requireNonNull(message, "message must not be null");
            Objects.requireNonNull(scannedAt, "scannedAt must not be null");
        }
    }

    record OverstayFlagged(
            long visitId,
            long visitorId,
            Duration overdueBy,
            Instant detectedAt) implements GateScanOutcome {

        public OverstayFlagged {
            Objects.requireNonNull(overdueBy, "overdueBy must not be null");
            Objects.requireNonNull(detectedAt, "detectedAt must not be null");
        }
    }

    static String formatOutcome(GateScanOutcome outcome) {
        return switch (outcome) {
            case AccessGranted granted -> "GRANTED [" + granted.action() + "] visit=" + granted.visitId()
                    + " pass=" + granted.passCode() + " (" + granted.latencyMs() + " ms)";
            case AccessDenied denied -> "DENIED [" + denied.denyReason() + "] pass=" + denied.passCode()
                    + ": " + denied.message();
            case OverstayFlagged overstay -> "OVERSTAY visit=" + overstay.visitId()
                    + " overdueBy=" + overstay.overdueBy().toMinutes() + " min";
        };
    }
}
