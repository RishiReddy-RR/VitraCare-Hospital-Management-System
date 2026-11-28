package com.hospital.hms.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DateInputTest {
    @Test
    void parsesIsoDatesAndAllowsOptionalBlank() {
        assertEquals(LocalDate.of(1990, 5, 10),
                DateInput.parseRequiredIsoDate("1990-05-10", "Date of birth"));
        assertNull(DateInput.parseOptionalIsoDate("  ", "Date of birth"));
    }

    @Test
    void rejectsNonIsoAndImpossibleDates() {
        assertThrows(IllegalArgumentException.class,
                () -> DateInput.parseRequiredIsoDate("10/05/1990", "Date of birth"));
        assertThrows(IllegalArgumentException.class,
                () -> DateInput.parseRequiredIsoDate("1990-02-29", "Date of birth"));
        assertThrows(IllegalArgumentException.class,
                () -> DateInput.parseRequiredIsoDate("1990-5-10", "Date of birth"));
    }

    @Test
    void parsesAndFormatsPatientBirthDatesAsDayMonthYear() {
        LocalDate birthday = LocalDate.of(1990, 5, 10);

        assertEquals(birthday, DateInput.parseOptionalDateOfBirth("10-05-1990"));
        assertEquals(LocalDate.of(2024, 2, 29),
                DateInput.parseOptionalDateOfBirth("29-02-2024"));
        assertEquals("10-05-1990", DateInput.formatDateOfBirth(birthday));
        assertEquals("", DateInput.formatDateOfBirth(null));
        assertNull(DateInput.parseOptionalDateOfBirth(""));
        assertNull(DateInput.parseOptionalDateOfBirth("   "));
    }

    @Test
    void rejectsImpossibleAndWrongFormatBirthDates() {
        assertThrows(IllegalArgumentException.class,
                () -> DateInput.parseOptionalDateOfBirth("31-02-1990"));
        assertThrows(IllegalArgumentException.class,
                () -> DateInput.parseOptionalDateOfBirth("29-02-1991"));
        assertThrows(IllegalArgumentException.class,
                () -> DateInput.parseOptionalDateOfBirth("1990-05-10"));
        assertThrows(IllegalArgumentException.class,
                () -> DateInput.parseOptionalDateOfBirth("1-5-1990"));
    }
}
