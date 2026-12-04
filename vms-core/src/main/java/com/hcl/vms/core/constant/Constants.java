package com.hcl.vms.core.constant;

/**
 * Central domain constants for the Visitor Management System (JFS-50).
 *
 * <p>Eliminates magic numbers and shared literals across domain models,
 * validation guards, and gate operations.
 */
public final class Constants {

    /** NFR-P1: Maximum retention period for visitor ID images in days. */
    public static final int ID_IMAGE_RETENTION_DAYS = 30;

    /** NFR-P3: Target maximum latency for gate QR scan verification in milliseconds. */
    public static final long MAX_GATE_SCAN_LATENCY_MS = 300L;

    /** Minimum allowed scheduled visit window in minutes. */
    public static final int MIN_VISIT_DURATION_MINUTES = 15;

    /** Maximum allowed single visit window in hours. */
    public static final int MAX_VISIT_DURATION_HOURS = 12;

    /** Default QR pass validity grace window in minutes. */
    public static final int DEFAULT_PASS_EXPIRY_MINUTES = 480;

    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_EMAIL_LENGTH = 150;
    public static final int MAX_PURPOSE_LENGTH = 250;
    public static final int MIN_PHONE_DIGITS = 10;
    public static final int MAX_PHONE_DIGITS = 15;
    public static final int MIN_GOV_ID_LENGTH = 4;
    public static final int MASK_VISIBLE_SUFFIX_LENGTH = 4;

    public static final String MASK_PREFIX = "****";
    public static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    public static final String PHONE_REGEX = "^\\+?[0-9]{10,15}$";
    public static final String DEFAULT_DEPARTMENT = "General";

    private Constants() {
        throw new UnsupportedOperationException("Constants utility class cannot be instantiated");
    }
}
