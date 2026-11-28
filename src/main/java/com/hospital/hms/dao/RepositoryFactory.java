package com.hospital.hms.dao;

import com.hospital.hms.config.AppConfig;

public final class RepositoryFactory {
    private static final DemoHospitalStore DEMO_STORE = new DemoHospitalStore();

    private RepositoryFactory() {}

    public static PatientDAO patients() {
        return AppConfig.demoMode() ? DEMO_STORE.patients() : new JdbcPatientDAO();
    }

    public static DoctorDAO doctors() {
        return AppConfig.demoMode() ? DEMO_STORE.doctors() : new JdbcDoctorDAO();
    }

    public static AppointmentDAO appointments() {
        return AppConfig.demoMode() ? DEMO_STORE.appointments() : new JdbcAppointmentDAO();
    }

    public static MedicalRecordDAO medicalRecords() {
        return AppConfig.demoMode() ? DEMO_STORE.medicalRecords() : new JdbcMedicalRecordDAO();
    }

    public static BillingDAO billing() {
        return AppConfig.demoMode() ? DEMO_STORE.billing() : new JdbcBillingDAO();
    }

    public static DashboardDAO dashboard() {
        return AppConfig.demoMode() ? DEMO_STORE : new JdbcDashboardDAO();
    }
}
