package com.hcl.vms.core.modern;

import com.hcl.vms.core.enums.VisitStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable Java 21 DTO records for signed QR pass claims, masked visitor summaries,
 * and daily visitor analytics (FR4, FR8, NFR-P4).
 */
public final class VmsModernDtos {

    private VmsModernDtos() {
    }

    public record PassClaims(
            long passId,
            long visitId,
            long visitorId,
            String passCode,
            Instant validFrom,
            Instant validUntil,
            String signature) {

        public PassClaims {
            if (passId <= 0 || visitId <= 0 || visitorId <= 0) {
                throw new IllegalArgumentException("IDs in PassClaims must be positive");
            }
            Objects.requireNonNull(passCode, "passCode must not be null");
            Objects.requireNonNull(validFrom, "validFrom must not be null");
            Objects.requireNonNull(validUntil, "validUntil must not be null");
            Objects.requireNonNull(signature, "signature must not be null");
            if (!validUntil.isAfter(validFrom)) {
                throw new IllegalArgumentException("validUntil must be after validFrom");
            }
        }
    }

    public record VisitorSummaryDto(
            long id,
            String fullName,
            String company,
            String governmentIdDisplay,
            boolean blacklisted) {
    }

    public record DailyAnalyticsRecord(
            LocalDate reportDate,
            long totalVisits,
            long preRegisteredCount,
            long walkInCount,
            long checkedInCount,
            long checkedOutCount,
            Map<VisitStatus, Long> statusBreakdown) {

        public DailyAnalyticsRecord {
            Objects.requireNonNull(reportDate, "reportDate must not be null");
            statusBreakdown = Map.copyOf(statusBreakdown);
        }
    }
}
