package com.hcl.vms.core.app;

import com.hcl.vms.core.model.BaseEntity;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.LocalDateTime;

/**
 * Core Java representation of a signed, time-bound QR visitor pass (FR4, NFR-P2).
 */
public class SignedVisitorPass extends BaseEntity {

    private final long visitId;
    private final long visitorId;
    private final String passCode;
    private final LocalDateTime validFrom;
    private final LocalDateTime validUntil;
    private final String signature;
    private boolean revoked;

    public SignedVisitorPass(
            long id,
            long visitId,
            long visitorId,
            String passCode,
            LocalDateTime validFrom,
            LocalDateTime validUntil,
            String signature) {
        super(id, "passId");
        this.visitId = ValidationSupport.requirePositiveId(visitId, "visitId");
        this.visitorId = ValidationSupport.requirePositiveId(visitorId, "visitorId");
        this.passCode = ValidationSupport.requireNonBlank(passCode, "passCode", 64);
        this.validFrom = ValidationSupport.requireNonNullValue(validFrom, "validFrom");
        this.validUntil = ValidationSupport.requireNonNullValue(validUntil, "validUntil");
        this.signature = ValidationSupport.requireNonBlank(signature, "signature", 128);
        this.revoked = false;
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

    public String getSignature() {
        return signature;
    }

    public boolean isRevoked() {
        return revoked;
    }

    public void revoke() {
        this.revoked = true;
        markUpdated();
    }

    public boolean isWithinValidity(LocalDateTime scanTime) {
        return !scanTime.isBefore(validFrom) && !scanTime.isAfter(validUntil);
    }

    @Override
    public String entitySummary() {
        return "SignedVisitorPass#" + getId() + " (code=" + passCode + ", visitId=" + visitId + ", revoked=" + revoked + ")";
    }
}
