package com.hcl.vms.visitor.domain;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.visitor.entity.VisitEntity;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.security.VisitorJwtProperties;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VisitorPassAndFactoryTest {

    private static final String SECRET = "test-only-synthetic-jwt-signing-key-32bytes-minimum-2026";

    @Test
    void shouldBuildVerifyAndEnforceTimeWindowOnSignedPass() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 20, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 20, 17, 0);

        VisitorEntity visitor = mock(VisitorEntity.class);
        when(visitor.getId()).thenReturn(22L);
        VisitEntity visit = mock(VisitEntity.class);
        when(visit.getId()).thenReturn(105L);
        when(visit.getVisitor()).thenReturn(visitor);
        when(visit.getStatus()).thenReturn(VisitStatus.APPROVED);
        when(visit.getScheduledStart()).thenReturn(start);
        when(visit.getScheduledEnd()).thenReturn(end);

        PassFactory factory = new PassFactory(new VisitorJwtProperties(SECRET));
        VisitorPass pass = factory.createPass(visit, 7L);

        assertEquals("VMS-PASS-0007-105", pass.getPassCode());
        assertTrue(factory.verifySignature(pass));
        assertTrue(pass.isValidAt(start.plusHours(2)));
        assertFalse(pass.isValidAt(end.plusMinutes(1)));

        VisitorPass tampered = VisitorPass.builder()
                .visitId(pass.getVisitId())
                .visitorId(pass.getVisitorId())
                .passCode(pass.getPassCode())
                .validFrom(pass.getValidFrom())
                .validUntil(pass.getValidUntil())
                .qrPayload(pass.getQrPayload() + "|tampered")
                .signature(pass.getSignature())
                .build();
        assertFalse(factory.verifySignature(tampered));
    }

    @Test
    void shouldRejectInvalidBuilderInputsAndNonApprovedVisit() {
        assertThrows(IllegalStateException.class, () -> new PassFactory(new VisitorJwtProperties("short")));

        LocalDateTime now = LocalDateTime.of(2026, 12, 20, 10, 0);
        assertThrows(IllegalArgumentException.class, () -> VisitorPass.builder()
                .visitId(1L)
                .visitorId(2L)
                .passCode("VMS-PASS-0001-1")
                .validFrom(now)
                .validUntil(now.minusMinutes(1))
                .qrPayload("payload")
                .signature("sig")
                .build());

        VisitEntity pending = mock(VisitEntity.class);
        when(pending.getId()).thenReturn(10L);
        when(pending.getStatus()).thenReturn(VisitStatus.PENDING);
        PassFactory factory = new PassFactory(new VisitorJwtProperties(SECRET));
        assertThrows(IllegalStateException.class, () -> factory.createPass(pending, 1L));
    }
}
