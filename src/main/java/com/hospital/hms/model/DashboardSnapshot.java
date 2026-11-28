package com.hospital.hms.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class DashboardSnapshot {
    private final int patientCount;
    private final int doctorCount;
    private final int appointmentsToday;
    private final int pendingAppointments;
    private final int completedAppointments;
    private final int pendingBills;
    private final BigDecimal totalRevenue;
    private final BigDecimal outstandingBalance;
    private final int[] appointmentActivity;
    private final int[] patientRegistrations;
    private final Map<AppointmentStatus, Integer> appointmentStatuses;
    private final List<AppointmentSummary> recentAppointments;

    public DashboardSnapshot(int patientCount, int doctorCount, int appointmentsToday,
                             int pendingAppointments, int completedAppointments, int pendingBills,
                             BigDecimal totalRevenue, BigDecimal outstandingBalance,
                             int[] appointmentActivity, int[] patientRegistrations,
                             Map<AppointmentStatus, Integer> appointmentStatuses,
                             List<AppointmentSummary> recentAppointments) {
        this.patientCount = patientCount;
        this.doctorCount = doctorCount;
        this.appointmentsToday = appointmentsToday;
        this.pendingAppointments = pendingAppointments;
        this.completedAppointments = completedAppointments;
        this.pendingBills = pendingBills;
        this.totalRevenue = totalRevenue;
        this.outstandingBalance = outstandingBalance;
        this.appointmentActivity = appointmentActivity.clone();
        this.patientRegistrations = patientRegistrations.clone();
        this.appointmentStatuses = Map.copyOf(appointmentStatuses);
        this.recentAppointments = List.copyOf(recentAppointments);
    }

    public int getPatientCount() { return patientCount; }
    public int getDoctorCount() { return doctorCount; }
    public int getAppointmentsToday() { return appointmentsToday; }
    public int getPendingAppointments() { return pendingAppointments; }
    public int getCompletedAppointments() { return completedAppointments; }
    public int getPendingBills() { return pendingBills; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public BigDecimal getOutstandingBalance() { return outstandingBalance; }
    public int[] getAppointmentActivity() { return appointmentActivity.clone(); }
    public int[] getPatientRegistrations() { return patientRegistrations.clone(); }
    public Map<AppointmentStatus, Integer> getAppointmentStatuses() { return appointmentStatuses; }
    public List<AppointmentSummary> getRecentAppointments() { return recentAppointments; }
}
