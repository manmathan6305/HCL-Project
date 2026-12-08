package com.hcl.vms.core.modern;

import java.time.LocalDateTime;

/**
 * Custom functional interfaces enabling concise lambda expressions for domain rules
 * and notification adapters.
 */
public final class VmsFunctionalContracts {

    private VmsFunctionalContracts() {
    }

    @FunctionalInterface
    public interface VisitRule<T> {
        boolean test(T target, LocalDateTime referenceTime);

        default VisitRule<T> and(VisitRule<T> other) {
            return (target, ref) -> this.test(target, ref) && other.test(target, ref);
        }
    }

    @FunctionalInterface
    public interface NotificationSender {
        void send(String recipientEmail, String subject, String messageBody);
    }
}
