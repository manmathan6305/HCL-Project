package com.hcl.vms.core.collection;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CollectionsFrameworkTest {

    private final LocalDateTime day1Start = LocalDateTime.of(2026, 12, 4, 9, 0);
    private final LocalDateTime day2Start = LocalDateTime.of(2026, 12, 5, 11, 0);
    private final LocalDateTime day3Start = LocalDateTime.of(2026, 12, 6, 14, 0);

    @Test
    void shouldSortWithComparableAndComparatorAndGroupBySortedDateInTreeMap() {
        VisitorVisitDirectory directory = new VisitorVisitDirectory();
        Visitor v1 = new Visitor(1L, "Zara Khan", "zara@vendor.com", "9876543210", "Zeta", "ID-1001");
        Visitor v2 = new Visitor(2L, "Ananya Iyer", "ananya@partner.com", "9876543211", "Alpha", "ID-1002");
        directory.registerVisitor(v1);
        directory.registerVisitor(v2);

        Visit lateVisit = new Visit(10L, 1L, 101L, "Late", VisitType.PRE_REGISTERED, day3Start, day3Start.plusHours(1), 101L);
        Visit earlyVisit = new Visit(11L, 2L, 101L, "Early", VisitType.PRE_REGISTERED, day1Start, day1Start.plusHours(1), 101L);
        Visit midVisit = new Visit(12L, 1L, 102L, "Mid", VisitType.WALK_IN, day2Start, day2Start.plusHours(2), 201L);
        midVisit.approve();

        directory.recordVisit(lateVisit);
        directory.recordVisit(earlyVisit);
        directory.recordVisit(midVisit);

        List<Visitor> searched = directory.searchVisitorsByKeyword("a");
        assertEquals(2, searched.size());
        assertEquals("Ananya Iyer", searched.get(0).getFullName());

        List<Visit> naturalAsc = directory.filterVisits(null, null, null);
        assertEquals(List.of(11L, 12L, 10L), naturalAsc.stream().map(Visit::getId).toList());

        List<Visit> host101Desc = directory.filterVisits(VisitStatus.PENDING, 101L, VisitComparators.BY_SCHEDULE_DESC);
        assertEquals(List.of(10L, 11L), host101Desc.stream().map(Visit::getId).toList());

        Map<LocalDate, List<Visit>> sortedDates = directory.getVisitsGroupedBySortedDate();
        assertEquals(
                List.of(LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 6)),
                List.copyOf(sortedDates.keySet()));
    }

    @Test
    void shouldSafelyIterateAndRemoveFromQueueAndMapWithoutConcurrentModification() {
        VisitorVisitDirectory directory = new VisitorVisitDirectory();
        Visitor v1 = new Visitor(1L, "Meera", "meera@mail.com", "9876543210", "Org", "ID-5555");
        directory.registerVisitor(v1);

        Visit staleWalkIn = new Visit(21L, 1L, 101L, "Stale", VisitType.WALK_IN, day1Start, day1Start.plusHours(1), 201L);
        Visit activeWalkIn = new Visit(22L, 1L, 101L, "Active", VisitType.WALK_IN, day2Start, day2Start.plusHours(2), 201L);
        Visit rejectedPast = new Visit(23L, 1L, 101L, "Rejected", VisitType.PRE_REGISTERED, day1Start, day1Start.plusHours(1), 101L);
        rejectedPast.reject();

        directory.recordVisit(staleWalkIn);
        directory.recordVisit(activeWalkIn);
        directory.recordVisit(rejectedPast);

        GateQueueManager queueManager = new GateQueueManager();
        queueManager.enqueueWalkIn(staleWalkIn);
        queueManager.enqueueWalkIn(activeWalkIn);
        assertEquals(2, queueManager.queueSize());

        int purgedQueue = queueManager.purgeStaleQueueEntriesSafely(day1Start.plusHours(2));
        assertEquals(1, purgedQueue);
        assertEquals(1, queueManager.queueSize());
        assertEquals(22L, queueManager.pollNextWalkIn().getId());

        int purgedMap = directory.purgeTerminalVisitsBefore(day1Start.plusHours(2));
        assertEquals(2, purgedMap);
        assertEquals(1, directory.filterVisits(null, null, null).size());

        queueManager.addBlacklistIdentifier("  blocked@Mail.com ");
        Visitor blockedByEmail = new Visitor(2L, "Test", "BLOCKED@mail.com", "9999999999", "Co", "GOV-9999");
        assertTrue(queueManager.isBlacklisted(blockedByEmail));
        assertTrue(queueManager.removeBlacklistIdentifier("blocked@mail.com"));
        assertFalse(queueManager.isBlacklisted(blockedByEmail));
    }
}
