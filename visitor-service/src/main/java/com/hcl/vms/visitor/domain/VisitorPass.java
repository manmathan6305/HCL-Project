package com.hcl.vms.visitor.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Immutable signed, time-bound visitor gate pass constructed via {@link Builder} (NFR-P2).
 */
public final class VisitorPass {

    private final long visitId;
    private final long visitorId;
    private final String passCode;
    private final LocalDateTime validFrom;
    private final LocalDateTime validUntil;
    private final String qrPayload;
    private final String signature;

    private VisitorPass(Builder builder) {
        this.visitId = builder.visitId;
        this.visitorId = builder.visitorId;
        this.passCode = builder.passCode;
        this.validFrom = builder.validFrom;
        this.validUntil = builder.validUntil;
        this.qrPayload = builder.qrPayload;
        this.signature = builder.signature;
    }

    public static Builder builder() {
        return new Builder();
    }

    public long getVisitId() {
        return visitId;
    }

    public long getVisitorId() {
        return visitorId;
    }

    public String getPassCode() {
        return passCode;
    }

    public LocalDateTime getValidFrom() {
        return validFrom;
    }

    public LocalDateTime getValidUntil() {
        return validUntil;
    }

    public String getQrPayload() {
        return qrPayload;
    }

    public String getSignature() {
        return signature;
    }

    /**
     * Checks whether the pass is within its scheduled entry validity window.
     */
    public boolean isValidAt(LocalDateTime scanTime) {
        Objects.requireNonNull(scanTime, "scanTime must not be null");
        return !scanTime.isBefore(validFrom) && !scanTime.isAfter(validUntil);
    }

    /**
     * Fluent Builder enforcing invariants before instantiating {@link VisitorPass}.
     */
    public static final class Builder {

        private long visitId;
        private long visitorId;
        private String passCode;
        private LocalDateTime validFrom;
        private LocalDateTime validUntil;
        private String qrPayload;
        private String signature;

        private Builder() {
        }

        public Builder visitId(long visitId) {
            this.visitId = visitId;
            return this;
        }

        public Builder visitorId(long visitorId) {
            this.visitorId = visitorId;
            return this;
        }

        public Builder passCode(String passCode) {
            this.passCode = passCode;
            return this;
        }

        public Builder validFrom(LocalDateTime validFrom) {
            this.validFrom = validFrom;
            return this;
        }

        public Builder validUntil(LocalDateTime validUntil) {
            this.validUntil = validUntil;
            return this;
        }

        public Builder qrPayload(String qrPayload) {
            this.qrPayload = qrPayload;
            return this;
        }

        public Builder signature(String signature) {
            this.signature = signature;
            return this;
        }

        /**
         * Validates required fields and temporal bounds before building the pass.
         */
        public VisitorPass build() {
            if (visitId <= 0) {
                throw new IllegalArgumentException("visitId must be positive");
            }
            if (visitorId <= 0) {
                throw new IllegalArgumentException("visitorId must be positive");
            }
            if (passCode == null || passCode.isBlank()) {
                throw new IllegalArgumentException("passCode must not be blank");
            }
            Objects.requireNonNull(validFrom, "validFrom must not be null");
            Objects.requireNonNull(validUntil, "validUntil must not be null");
            if (validUntil.isBefore(validFrom)) {
                throw new IllegalArgumentException("validUntil must not precede validFrom");
            }
            if (qrPayload == null || qrPayload.isBlank()) {
                throw new IllegalArgumentException("qrPayload must not be blank");
            }
            if (signature == null || signature.isBlank()) {
                throw new IllegalArgumentException("signature must not be blank");
            }
            return new VisitorPass(this);
        }
    }
}
