package com.hcl.vms.visitor.domain;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.visitor.entity.VisitEntity;
import com.hcl.vms.visitor.security.VisitorJwtProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Objects;

/**
 * Factory creating HMAC-SHA256 signed, time-bound {@link VisitorPass} instances for approved visits (NFR-P2).
 */
@Component
public class PassFactory {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int MIN_SECRET_BYTES = 32;

    private final byte[] secretBytes;

    public PassFactory(VisitorJwtProperties properties) {
        if (properties.secret() == null
                || properties.secret().getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT/QR secret (vms.jwt.secret) must be configured with at least 32 bytes");
        }
        this.secretBytes = properties.secret().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Generates a signed QR pass for an approved {@link VisitEntity}.
     */
    public VisitorPass createPass(VisitEntity visit, long sequenceNumber) {
        Objects.requireNonNull(visit, "visit must not be null");
        if (visit.getStatus() != VisitStatus.APPROVED) {
            throw new IllegalStateException(
                    "Cannot issue VisitorPass for non-APPROVED visit #" + visit.getId());
        }
        if (sequenceNumber <= 0) {
            throw new IllegalArgumentException("sequenceNumber must be positive");
        }

        long visitId = Objects.requireNonNull(visit.getId(), "visit.id must not be null");
        long visitorId = Objects.requireNonNull(visit.getVisitor().getId(), "visitor.id must not be null");
        String passCode = String.format("VMS-PASS-%04d-%d", sequenceNumber, visitId);
        String payload = passCode + "|" + visitId + "|" + visitorId + "|"
                + visit.getScheduledStart() + "|" + visit.getScheduledEnd();
        String signature = signPayload(payload);

        return VisitorPass.builder()
                .visitId(visitId)
                .visitorId(visitorId)
                .passCode(passCode)
                .validFrom(visit.getScheduledStart())
                .validUntil(visit.getScheduledEnd())
                .qrPayload(payload)
                .signature(signature)
                .build();
    }

    /**
     * Performs constant-time HMAC signature verification to prevent timing side-channels.
     */
    public boolean verifySignature(VisitorPass pass) {
        Objects.requireNonNull(pass, "pass must not be null");
        String expected = signPayload(pass.getQrPayload());
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                pass.getSignature().getBytes(StandardCharsets.UTF_8));
    }

    private String signPayload(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256 pass signature", ex);
        }
    }
}
