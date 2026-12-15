package com.hcl.vms.visitor.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Custom Jakarta Bean Validation constraint verifying scheduled visit window duration bounds.
 */
@Documented
@Constraint(validatedBy = TimeWindowValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidTimeWindow {

    String message() default "Visit time window must end after start and stay within 15 minutes to 12 hours";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
