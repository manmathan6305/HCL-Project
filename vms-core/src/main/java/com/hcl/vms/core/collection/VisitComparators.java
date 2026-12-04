package com.hcl.vms.core.collection;

import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;

import java.util.Comparator;

/**
 * Reusable {@link Comparator} implementations for sorting visits and visitors.
 */
public final class VisitComparators {

    public static final Comparator<Visit> BY_SCHEDULE_ASC =
            Comparator.comparing(Visit::getScheduledStart).thenComparingLong(Visit::getId);

    public static final Comparator<Visit> BY_SCHEDULE_DESC = BY_SCHEDULE_ASC.reversed();

    public static final Comparator<Visit> BY_STATUS_THEN_START =
            Comparator.comparing(Visit::getStatus).thenComparing(BY_SCHEDULE_ASC);

    public static final Comparator<Visitor> VISITOR_BY_NAME_ASC =
            Comparator.comparing(Visitor::getFullName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparingLong(Visitor::getId);

    private VisitComparators() {
        throw new UnsupportedOperationException("VisitComparators utility class cannot be instantiated");
    }
}
