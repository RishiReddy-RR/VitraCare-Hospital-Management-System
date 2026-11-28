package com.hospital.hms.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;

public final class DateInput {
    private static final Pattern ISO_DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern DISPLAY_DATE = Pattern.compile("\\d{2}-\\d{2}-\\d{4}");
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT);

    private DateInput() {}

    public static LocalDate parseRequiredIsoDate(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required (YYYY-MM-DD).");
        }
        String normalized = value.trim();
        if (!ISO_DATE.matcher(normalized).matches()) {
            throw new IllegalArgumentException(fieldName + " must use YYYY-MM-DD.");
        }
        try {
            return LocalDate.parse(normalized, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(fieldName + " must use YYYY-MM-DD.", e);
        }
    }

    public static LocalDate parseOptionalIsoDate(String value, String fieldName) {
        return value == null || value.isBlank() ? null : parseRequiredIsoDate(value, fieldName);
    }

    public static LocalDate parseOptionalDateOfBirth(String value) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.trim();
        if (!DISPLAY_DATE.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Date of birth must use DD-MM-YYYY.");
        }
        try {
            return LocalDate.parse(normalized, DISPLAY_FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Date of birth must be a valid DD-MM-YYYY date.", e);
        }
    }

    public static String formatDateOfBirth(LocalDate date) {
        return date == null ? "" : DISPLAY_FORMAT.format(date);
    }
}
