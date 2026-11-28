package com.hospital.hms.util;

import java.util.regex.Pattern;

public final class ValidationUtils {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9][0-9\\s()\\-]{4,38}$");

    private ValidationUtils() {}

    public static String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be no more than " + maxLength + " characters.");
        }
        return normalized;
    }

    public static String optional(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be no more than " + maxLength + " characters.");
        }
        return normalized;
    }

    public static String email(String value) {
        String normalized = optional(value, "Email", 254);
        if (normalized != null && !EMAIL.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        return normalized;
    }

    public static String phone(String value) {
        String normalized = optional(value, "Phone number", 40);
        if (normalized != null && !PHONE.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Enter a valid phone number.");
        }
        return normalized;
    }
}
