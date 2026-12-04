package com.hcl.vms.core.collection;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * In-memory directory demonstrating {@link HashMap} (O(1) key lookup) vs {@link TreeMap}
 * (sorted date-bucketed reporting), alongside {@link List} search, filtering, sorting,
 * and safe iteration.
 */
public class VisitorVisitDirectory {

    // HashMap: O(1) average lookup by unique ID
    private final Map<Long, Visitor> visitorsById = new HashMap<>();
    private final Map<Long, Visit> visitsById = new HashMap<>();

    // TreeMap: keeps visit dates sorted in natural chronological order for reporting
    private final TreeMap<LocalDate, List<Visit>> visitsByDate = new TreeMap<>();

    public void registerVisitor(Visitor visitor) {
        ValidationSupport.requireNonNullValue(visitor, "visitor");
        visitorsById.put(visitor.getId(), visitor);
    }

    public void recordVisit(Visit visit) {
        ValidationSupport.requireNonNullValue(visit, "visit");
        if (!visitorsById.containsKey(visit.getVisitorId())) {
            throw new ResourceNotFoundException("Visitor", visit.getVisitorId());
        }
        visitsById.put(visit.getId(), visit);
        LocalDate visitDate = visit.getScheduledStart().toLocalDate();
        visitsByDate.computeIfAbsent(visitDate, ignored -> new ArrayList<>()).add(visit);
    }

    public Visitor getVisitorOrThrow(long visitorId) {
        Visitor visitor = visitorsById.get(visitorId);
        if (visitor == null) {
            throw new ResourceNotFoundException("Visitor", visitorId);
        }
        return visitor;
    }

    public Visit getVisitOrThrow(long visitId) {
        Visit visit = visitsById.get(visitId);
        if (visit == null) {
            throw new ResourceNotFoundException("Visit", visitId);
        }
        return visit;
    }

    public List<Visitor> searchVisitorsByKeyword(String keyword) {
        String needle = keyword == null ? "" : keyword.trim().toLowerCase();
        List<Visitor> matches = new ArrayList<>();
        for (Visitor visitor : visitorsById.values()) {
            if (needle.isEmpty()
                    || visitor.getFullName().toLowerCase().contains(needle)
                    || visitor.getEmail().contains(needle)
                    || visitor.getCompany().toLowerCase().contains(needle)) {
                matches.add(visitor);
            }
        }
        matches.sort(VisitComparators.VISITOR_BY_NAME_ASC);
        return matches;
    }

    public List<Visit> filterVisits(VisitStatus statusFilter, Long hostIdFilter, Comparator<Visit> comparator) {
        List<Visit> filtered = new ArrayList<>();
        for (Visit visit : visitsById.values()) {
            boolean matchesStatus = statusFilter == null || visit.getStatus() == statusFilter;
            boolean matchesHost = hostIdFilter == null || visit.getHostUserId() == hostIdFilter;
            if (matchesStatus && matchesHost) {
                filtered.add(visit);
            }
        }
        if (comparator != null) {
            filtered.sort(comparator);
        } else {
            Collections.sort(filtered);
        }
        return filtered;
    }

    /**
     * Returns an unmodifiable view of visits grouped by sorted calendar date via {@link TreeMap}.
     */
    public Map<LocalDate, List<Visit>> getVisitsGroupedBySortedDate() {
        TreeMap<LocalDate, List<Visit>> snapshot = new TreeMap<>();
        for (Map.Entry<LocalDate, List<Visit>> entry : visitsByDate.entrySet()) {
            List<Visit> sortedDayVisits = new ArrayList<>(entry.getValue());
            Collections.sort(sortedDayVisits);
            snapshot.put(entry.getKey(), Collections.unmodifiableList(sortedDayVisits));
        }
        return Collections.unmodifiableMap(snapshot);
    }

    /**
     * Demonstrates safe removal from a {@link Map} via entrySet iterator without {@code ConcurrentModificationException}.
     */
    public int purgeTerminalVisitsBefore(LocalDateTime cutoffTime) {
        ValidationSupport.requireNonNullValue(cutoffTime, "cutoffTime");
        int removed = 0;
        Iterator<Map.Entry<Long, Visit>> mapIterator = visitsById.entrySet().iterator();
        while (mapIterator.hasNext()) {
            Visit visit = mapIterator.next().getValue();
            if (visit.getStatus().isTerminal() && visit.getScheduledEnd().isBefore(cutoffTime)) {
                mapIterator.remove();
                removeFromDateIndexSafely(visit);
                removed++;
            }
        }
        return removed;
    }

    private void removeFromDateIndexSafely(Visit target) {
        LocalDate date = target.getScheduledStart().toLocalDate();
        List<Visit> dayList = visitsByDate.get(date);
        if (dayList == null) {
            return;
        }
        Iterator<Visit> listIterator = dayList.iterator();
        while (listIterator.hasNext()) {
            if (listIterator.next().getId() == target.getId()) {
                listIterator.remove();
                break;
            }
        }
        if (dayList.isEmpty()) {
            visitsByDate.remove(date);
        }
    }
}
