package com.hcl.vms.visitor.validation;

import com.hcl.vms.core.constant.Constants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Validates {@link TimeWindowed} DTOs against {@link Constants#MIN_VISIT_DURATION_MINUTES}
 * and {@link Constants#MAX_VISIT_DURATION_HOURS}.
 */
public class TimeWindowValidator implements ConstraintValidator<ValidTimeWindow, TimeWindowed> {

    @Override
    public boolean isValid(TimeWindowed target, ConstraintValidatorContext context) {
        if (target == null || target.scheduledStart() == null || target.scheduledEnd() == null) {
            return true; // Null checks handled by field-level @NotNull annotations
        }
        LocalDateTime start = target.scheduledStart();
        LocalDateTime end = target.scheduledEnd();
        if (!end.isAfter(start)) {
            return buildViolation(context, "scheduledEnd must be strictly after scheduledStart");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < Constants.MIN_VISIT_DURATION_MINUTES) {
            return buildViolation(context,
                    "Visit window must be at least " + Constants.MIN_VISIT_DURATION_MINUTES + " minutes");
        }
        long maxMinutes = (long) Constants.MAX_VISIT_DURATION_HOURS * 60L;
        if (minutes > maxMinutes) {
            return buildViolation(context,
                    "Visit window must not exceed " + Constants.MAX_VISIT_DURATION_HOURS + " hours");
        }
        return true;
    }

    private boolean buildViolation(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode("scheduledEnd")
                .addConstraintViolation();
        return false;
    }
}
