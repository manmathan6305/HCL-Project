package com.hcl.vms.core.util;

import com.hcl.vms.core.constant.Constants;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Shared defensive validation helpers used by domain models to avoid duplicated checks.
 */
public final class ValidationSupport {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(Constants.EMAIL_REGEX);
    private static final Pattern PHONE_PATTERN = Pattern.compile(Constants.PHONE_REGEX);

    private ValidationSupport() {
        throw new UnsupportedOperationException("ValidationSupport utility class cannot be instantiated");
    }

    public static long requirePositiveId(long id, String fieldName) {
        if (id <= 0L) {
            throw new IllegalArgumentException(fieldName + " must be a positive number");
        }
        return id;
    }

    public static String requireNonBlank(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " must not exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    public static String requireValidEmail(String email) {
        String normalized = requireNonBlank(email, "email", Constants.MAX_EMAIL_LENGTH).toLowerCase();
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Invalid email format: " + email);
        }
        return normalized;
    }

    public static String requireValidPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("phone must not be blank");
        }
        String normalized = phone.trim().replaceAll("[\\s-]", "");
        if (!PHONE_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Phone must contain "
                    + Constants.MIN_PHONE_DIGITS + " to " + Constants.MAX_PHONE_DIGITS + " digits");
        }
        return normalized;
    }

    public static <T> T requireNonNullValue(T value, String fieldName) {
        return Objects.requireNonNull(value, fieldName + " must not be null");
    }
}
