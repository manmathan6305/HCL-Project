package com.hcl.vms.core.enums;

/**
 * Lifecycle states of a visitor request from creation through gate exit or expiration.
 */
public enum VisitStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED,
    CHECKED_IN,
    CHECKED_OUT,
    EXPIRED;

    /**
     * Checks whether transitioning from the current status to {@code target} is valid.
     *
     * @param target desired next status
     * @return {@code true} if the state machine allows the transition
     */
    public boolean canTransitionTo(VisitStatus target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case PENDING -> target == APPROVED || target == REJECTED || target == CANCELLED || target == EXPIRED;
            case APPROVED -> target == CHECKED_IN || target == CANCELLED || target == EXPIRED;
            case CHECKED_IN -> target == CHECKED_OUT;
            case REJECTED, CANCELLED, CHECKED_OUT, EXPIRED -> false;
        };
    }

    public boolean isTerminal() {
        return this == REJECTED || this == CANCELLED || this == CHECKED_OUT || this == EXPIRED;
    }
}
