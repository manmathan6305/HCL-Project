package com.hcl.vms.core.modern;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.modern.VmsFunctionalContracts.NotificationSender;
import com.hcl.vms.core.modern.VmsFunctionalContracts.VisitRule;
import com.hcl.vms.core.modern.VmsModernDtos.DailyAnalyticsRecord;
import com.hcl.vms.core.modern.VmsModernDtos.VisitorSummaryDto;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Modern Java 21 analytics and lookup service using Streams, Collectors, {@link Optional},
 * {@code java.time}, lambdas, records, and {@code switch} expressions.
 */
public class ModernVisitAnalyticsService {

    public static final VisitRule<Visit> OVERDUE_RULE = (visit, now) -> visit.isOverdue(now);
    public static final VisitRule<Visit> ACTIVE_WINDOW_RULE = (visit, now) -> visit.isWithinWindow(now);

    public Optional<Visit> findNextUpcomingApprovedVisit(
            List<Visit> visits,
            long visitorId,
            LocalDateTime referenceTime) {
        ValidationSupport.requireNonNullValue(visits, "visits");
        ValidationSupport.requireNonNullValue(referenceTime, "referenceTime");

        return visits.stream()
                .filter(v -> v.getVisitorId() == visitorId)
                .filter(v -> v.getStatus() == VisitStatus.APPROVED)
                .filter(v -> !v.getScheduledEnd().isBefore(referenceTime))
                .min(Comparator.comparing(Visit::getScheduledStart));
    }

    public List<Visit> findVisitsMatchingRule(
            List<Visit> visits,
            VisitRule<Visit> rule,
            LocalDateTime referenceTime) {
        ValidationSupport.requireNonNullValue(visits, "visits");
        ValidationSupport.requireNonNullValue(rule, "rule");
        ValidationSupport.requireNonNullValue(referenceTime, "referenceTime");

        return visits.stream()
                .filter(visit -> rule.test(visit, referenceTime))
                .sorted(Comparator.comparing(Visit::getScheduledStart))
                .toList();
    }

    public DailyAnalyticsRecord buildDailyReport(List<Visit> visits, LocalDate reportDate) {
        ValidationSupport.requireNonNullValue(visits, "visits");
        ValidationSupport.requireNonNullValue(reportDate, "reportDate");

        List<Visit> dayVisits = visits.stream()
                .filter(v -> v.getScheduledStart().toLocalDate().equals(reportDate))
                .toList();

        Map<VisitType, Long> byType = dayVisits.stream()
                .collect(Collectors.groupingBy(Visit::getVisitType, Collectors.counting()));

        Map<VisitStatus, Long> byStatus = dayVisits.stream()
                .collect(Collectors.groupingBy(
                        Visit::getStatus,
                        () -> new EnumMap<>(VisitStatus.class),
                        Collectors.counting()));

        return new DailyAnalyticsRecord(
                reportDate,
                dayVisits.size(),
                byType.getOrDefault(VisitType.PRE_REGISTERED, 0L),
                byType.getOrDefault(VisitType.WALK_IN, 0L),
                byStatus.getOrDefault(VisitStatus.CHECKED_IN, 0L),
                byStatus.getOrDefault(VisitStatus.CHECKED_OUT, 0L),
                byStatus);
    }

    public Map<LocalDate, DailyAnalyticsRecord> buildWeeklyReport(List<Visit> visits, LocalDate weekStart) {
        ValidationSupport.requireNonNullValue(visits, "visits");
        ValidationSupport.requireNonNullValue(weekStart, "weekStart");
        LocalDate weekEndExclusive = weekStart.plusDays(7);

        return visits.stream()
                .map(v -> v.getScheduledStart().toLocalDate())
                .filter(date -> !date.isBefore(weekStart) && date.isBefore(weekEndExclusive))
                .distinct()
                .sorted()
                .collect(Collectors.toMap(
                        date -> date,
                        date -> buildDailyReport(visits, date),
                        (a, b) -> a,
                        TreeMap::new));
    }

    /**
     * NFR-P4: Masks government IDs for HOST and VISITOR viewers using a Java 21 switch expression.
     */
    public List<VisitorSummaryDto> summarizeVisitorsForViewer(List<Visitor> visitors, User viewer) {
        ValidationSupport.requireNonNullValue(visitors, "visitors");
        ValidationSupport.requireNonNullValue(viewer, "viewer");

        boolean allowFullPii = switch (viewer.getRole()) {
            case ADMIN, SECURITY -> viewer.isActive();
            case HOST, VISITOR -> false;
        };

        return visitors.stream()
                .map(visitor -> new VisitorSummaryDto(
                        visitor.getId(),
                        visitor.getFullName(),
                        visitor.getCompany(),
                        allowFullPii ? visitor.getGovernmentIdNumber() : visitor.getMaskedGovernmentId(),
                        visitor.isBlacklisted()))
                .toList();
    }

    public List<GateScanOutcome.OverstayFlagged> notifyOverstays(
            List<Visit> visits,
            LocalDateTime now,
            NotificationSender sender) {
        ValidationSupport.requireNonNullValue(sender, "sender");

        return findVisitsMatchingRule(visits, OVERDUE_RULE, now).stream()
                .map(visit -> {
                    Duration overdue = Duration.between(visit.getScheduledEnd(), now);
                    sender.send(
                            "security-desk@hcl.com",
                            "Overstay Alert: Visit #" + visit.getId(),
                            "Visitor #" + visit.getVisitorId() + " overdue by " + overdue.toMinutes() + " minutes");
                    return new GateScanOutcome.OverstayFlagged(
                            visit.getId(),
                            visit.getVisitorId(),
                            overdue,
                            java.time.Instant.now());
                })
                .toList();
    }
}
