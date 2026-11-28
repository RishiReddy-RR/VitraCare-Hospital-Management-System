package com.hospital.hms.ui.appointment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.hospital.hms.model.Appointment;
import com.hospital.hms.model.AppointmentStatus;
import com.hospital.hms.model.AppointmentSummary;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import org.junit.jupiter.api.Test;

class AppointmentPanelSortTest {
    @Test
    void sortsAllFilteredAppointmentsBeforeThePageBoundary() {
        List<AppointmentSummary> source = new ArrayList<>();
        for (int i = 15; i >= 0; i--) {
            Appointment appointment = new Appointment(i + 1L, 1, 1,
                    LocalDate.of(2026, 12, 1), LocalTime.of(9, 0), 30, null,
                    AppointmentStatus.SCHEDULED, LocalDateTime.now());
            source.add(new AppointmentSummary(appointment,
                    String.format("Patient %02d", i), "Doctor"));
        }

        List<AppointmentSummary> sorted = AppointmentPanel.sortAppointments(source,
                List.of(new RowSorter.SortKey(1, SortOrder.ASCENDING)));

        assertEquals("Patient 00", sorted.get(0).getPatientName());
        assertEquals("Patient 14", sorted.get(14).getPatientName());
        assertEquals("Patient 15", sorted.get(15).getPatientName());
    }
}
