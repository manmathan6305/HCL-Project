package com.hcl.vms.core.model;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.enums.VisitType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisitTest {

    private final LocalDateTime baseStart = LocalDateTime.of(2026, 12, 4, 10, 0);
    private final LocalDateTime baseEnd = LocalDateTime.of(2026, 12, 4, 12, 0);

    @Test
    void shouldCompletePreRegisteredLifecycleAndCalculateProgress() {
        Visit visit = new Visit(
                501L,
                10L,
                101L,
                "Quarterly architecture review",
                VisitType.PRE_REGISTERED,
                baseStart,
                baseEnd,
                101L);

        assertEquals(VisitStatus.PENDING, visit.getStatus());
        assertEquals(120L, visit.getDurationMinutes());
        assertEquals(0, visit.calculateWindowProgressPercent(baseStart.minusMinutes(10)));
        assertEquals(50, visit.calculateWindowProgressPercent(baseStart.plusMinutes(60)));
        assertEquals(100, visit.calculateWindowProgressPercent(baseEnd.plusMinutes(5)));

        visit.approve();
        assertEquals(VisitStatus.APPROVED, visit.getStatus());

        visit.checkIn(baseStart.plusMinutes(15));
        assertEquals(VisitStatus.CHECKED_IN, visit.getStatus());
        assertFalse(visit.isOverdue(baseEnd.minusMinutes(1)));
        assertTrue(visit.isOverdue(baseEnd.plusMinutes(1)));

        visit.checkOut(baseEnd.plusMinutes(5));
        assertEquals(VisitStatus.CHECKED_OUT, visit.getStatus());
        assertFalse(visit.isOverdue(baseEnd.plusMinutes(10)));
    }

    @Test
    void shouldRejectInvalidTimeWindowsAndIllegalTransitions() {
        assertThrows(IllegalArgumentException.class, () -> new Visit(
                1L, 10L, 101L, "Reversed", VisitType.WALK_IN, baseEnd, baseStart, 201L));
        assertThrows(IllegalArgumentException.class, () -> new Visit(
                2L, 10L, 101L, "Too short", VisitType.WALK_IN, baseStart, baseStart.plusMinutes(10), 201L));
        assertThrows(IllegalArgumentException.class, () -> new Visit(
                3L, 10L, 101L, "Too long", VisitType.PRE_REGISTERED, baseStart, baseStart.plusHours(13), 101L));

        Visit walkIn = new Visit(
                4L, 10L, 101L, "Hardware delivery", VisitType.WALK_IN, baseStart, baseEnd, 201L);

        assertThrows(IllegalStateException.class, () -> walkIn.checkIn(baseStart));
        walkIn.approve();
        assertThrows(IllegalStateException.class, () -> walkIn.checkIn(baseStart.minusMinutes(1)));
        assertThrows(IllegalStateException.class, () -> walkIn.reschedule(baseStart.plusHours(1), baseEnd.plusHours(1)));
        assertThrows(IllegalStateException.class, () -> walkIn.checkOut(baseStart.plusMinutes(30)));
    }

    @Test
    void shouldExpireElapsedPendingOrApprovedVisit() {
        Visit pending = new Visit(
                5L, 10L, 101L, "Client sync", VisitType.PRE_REGISTERED, baseStart, baseEnd, 101L);

        assertFalse(pending.expireIfElapsed(baseEnd));
        assertTrue(pending.expireIfElapsed(baseEnd.plusSeconds(1)));
        assertEquals(VisitStatus.EXPIRED, pending.getStatus());
        assertTrue(pending.getStatus().isTerminal());
    }
}
