package com.hcl.vms.core.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisitorTest {

    @Test
    void shouldMaskGovernmentIdInAccessorAndToString() {
        Visitor visitor = new Visitor(
                10L,
                "Arjun Mehta",
                "Arjun.Mehta@Vendor.com",
                "9123456789",
                "Acme Tech",
                "AADHAR-9988-4321");

        assertEquals("arjun.mehta@vendor.com", visitor.getEmail());
        assertEquals("****4321", visitor.getMaskedGovernmentId());
        assertFalse(visitor.toString().contains("9988"));
        assertTrue(visitor.toString().contains("****4321"));
    }

    @Test
    void shouldTrackThirtyDayIdImageRetentionAndPurge() {
        LocalDateTime capturedAt = LocalDateTime.of(2026, 11, 1, 9, 0);
        Visitor visitor = new Visitor(
                11L,
                "Meera Rao",
                "meera@partner.com",
                "9876501234",
                "",
                "PASS8899",
                "uploads/ids/visitor-11.png",
                capturedAt,
                false,
                capturedAt);

        assertEquals("Independent", visitor.getCompany());
        assertFalse(visitor.isIdImageRetentionExpired(capturedAt.plusDays(29)));
        assertTrue(visitor.isIdImageRetentionExpired(capturedAt.plusDays(30)));

        visitor.purgeIdImage();
        assertNull(visitor.getIdImagePath());
        assertNull(visitor.getIdImageCapturedAt());
        assertFalse(visitor.isIdImageRetentionExpired(capturedAt.plusDays(35)));
    }

    @Test
    void shouldToggleBlacklistAndRejectShortGovId() {
        Visitor visitor = new Visitor(12L, "Ravi", "ravi@mail.com", "9876543210", "Org", "ID1234");
        assertFalse(visitor.isBlacklisted());

        visitor.markBlacklisted();
        assertTrue(visitor.isBlacklisted());

        visitor.clearBlacklist();
        assertFalse(visitor.isBlacklisted());

        assertThrows(IllegalArgumentException.class,
                () -> new Visitor(13L, "Bad", "bad@mail.com", "9876543210", "Org", "123"));
    }
}
