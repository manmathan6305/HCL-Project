package com.hcl.vms.visitor.validation;

import java.time.LocalDateTime;

/**
 * Contract implemented by visit scheduling DTOs validated by {@link ValidTimeWindow}.
 */
public interface TimeWindowed {

    LocalDateTime scheduledStart();

    LocalDateTime scheduledEnd();
}
