package com.hospital.hms.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hospital.hms.dao.DemoHospitalStore;
import com.hospital.hms.model.Appointment;
import com.hospital.hms.model.AppointmentStatus;
import com.hospital.hms.model.Bill;
import com.hospital.hms.model.Doctor;
import com.hospital.hms.model.DashboardSnapshot;
import com.hospital.hms.model.MedicalRecord;
import com.hospital.hms.model.Patient;
import com.hospital.hms.model.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HospitalWorkflowTest {
    private DemoHospitalStore store;
    private PatientService patients;
    private DoctorService doctors;
    private AppointmentService appointments;
    private MedicalRecordService records;
    private BillingService billing;

    @BeforeEach
    void setUp() {
        store = new DemoHospitalStore();
        patients = new PatientService(store.patients());
        doctors = new DoctorService(store.doctors());
        appointments = new AppointmentService(store.appointments());
        records = new MedicalRecordService(store.medicalRecords());
        billing = new BillingService(store.billing());
    }

    @Test
    void patientCrudValidatesAndPreservesSearch() throws Exception {
        Patient created = patients.register(patient("Jordan Lee"));
        assertEquals(1, patients.count());
        assertEquals(created.getId(), patients.findById(created.getId()).orElseThrow().getId());
        assertEquals(1, patients.search("Jordan").size());

        Patient updated = new Patient(created.getId(), "Jordan Rivera", created.getDateOfBirth(),
                created.getGender(), created.getPhone(), created.getEmail(), created.getAddress(),
                created.getBloodGroup(), created.getEmergencyContact(), created.getCreatedAt());
        assertTrue(patients.update(updated));
        assertEquals("Jordan Rivera", patients.findById(created.getId()).orElseThrow().getFullName());
        assertTrue(patients.delete(created.getId()));
        assertFalse(patients.findById(created.getId()).isPresent());
        assertThrows(IllegalArgumentException.class, () -> patients.register(
                new Patient(0, " ", null, null, null, null, null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> patients.register(
                new Patient(0, "Future DOB", LocalDate.now().plusDays(1), null, null, null,
                        null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> patients.update(
                new Patient(created.getId(), "Jordan Rivera", LocalDate.now().plusDays(1),
                        created.getGender(), created.getPhone(), created.getEmail(),
                        created.getAddress(), created.getBloodGroup(), created.getEmergencyContact(),
                        created.getCreatedAt())));
        assertThrows(java.sql.SQLException.class, () -> patients.update(
                new Patient(999, "Missing Patient", LocalDate.of(1990, 1, 1), "Other",
                        "555-0101", "missing@example.com", null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> patients.register(
                new Patient(0, "Invalid phone", null, null, "not-a-phone", null,
                        null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> patients.register(
                new Patient(0, "Invalid email", null, null, null, "not-an-email",
                        null, null, null, null)));
    }

    @Test
    void doctorCrudAndAvailabilityWork() throws Exception {
        Doctor created = doctors.register(doctor("Avery Patel"));
        assertEquals(1, doctors.count());
        assertEquals(1, doctors.search("Avery", "").size());
        assertTrue(doctors.setAvailability(created.getId(), false));
        assertFalse(doctors.findById(created.getId()).orElseThrow().isAvailable());

        Doctor updated = new Doctor(created.getId(), "Avery Patel", created.getGender(),
                "Cardiology", created.getQualification(), 9, created.getPhone(), created.getEmail(),
                new BigDecimal("125.50"), true, "Heart Center", created.getCreatedAt());
        assertTrue(doctors.update(updated));
        assertEquals("Cardiology", doctors.search("", "Cardiology").get(0).getSpecialization());
        assertTrue(doctors.delete(created.getId()));
        assertThrows(java.sql.SQLException.class, () -> doctors.update(
                new Doctor(999, "Missing Doctor", "Other", "General Medicine", "MD", 5,
                        "555-0110", "missing-doctor@example.com", new BigDecimal("85.00"),
                        true, "General", null)));
        assertThrows(IllegalArgumentException.class, () -> doctors.register(
                new Doctor(0, "Dr. Invalid", null, "", null, 0, null, null,
                        BigDecimal.ZERO, true, null, null)));
        assertThrows(IllegalArgumentException.class, () -> doctors.register(
                new Doctor(0, "Dr. Invalid Email", null, "General Medicine", "MD", 5,
                        "555-0110", "not-an-email", BigDecimal.ZERO, true, "General", null)));
    }

    @Test
    void appointmentConflictCancellationAndRescheduleAreEnforced() throws Exception {
        Patient patient = patients.register(patient("Morgan Chen"));
        Doctor doctor = doctors.register(doctor("Taylor Smith"));
        LocalDate date = LocalDate.now().plusDays(1);
        Appointment first = appointment(patient.getId(), doctor.getId(), date, LocalTime.of(10, 0));
        long firstId = appointments.book(first);
        assertEquals(1, appointments.search("Morgan", null).size());
        assertEquals(1, appointments.search(Long.toString(doctor.getId()), null).size());
        assertThrows(IllegalArgumentException.class, () -> appointments.book(
                appointment(patient.getId(), doctor.getId(), date, LocalTime.of(10, 15))));
        Doctor secondDoctor = doctors.register(doctor("Jordan Taylor"));
        Patient secondPatient = patients.register(patient("Other Patient"));
        assertThrows(IllegalArgumentException.class, () -> appointments.book(
                appointment(secondPatient.getId(), doctor.getId(), date, LocalTime.of(10, 15))));
        assertThrows(IllegalArgumentException.class, () -> appointments.book(
                appointment(patient.getId(), secondDoctor.getId(), date, LocalTime.of(10, 15))));
        doctors.setAvailability(secondDoctor.getId(), false);
        assertThrows(IllegalArgumentException.class, () -> appointments.book(
                appointment(patient.getId(), secondDoctor.getId(), date, LocalTime.of(11, 0))));

        assertTrue(appointments.reschedule(firstId, date, LocalTime.of(11, 0), 30));
        assertTrue(appointments.cancel(firstId));
        long afterCancellation = appointments.book(
                appointment(patient.getId(), doctor.getId(), date, LocalTime.of(11, 0)));
        assertTrue(afterCancellation > firstId);
        assertEquals(1, appointments.countOn(date));
        assertThrows(IllegalArgumentException.class, () -> appointments.book(
                appointment(999, doctor.getId(), date, LocalTime.of(12, 0))));
        assertThrows(IllegalArgumentException.class, () -> appointments.book(
                appointment(patient.getId(), doctor.getId(), LocalDate.now().minusDays(1),
                        LocalTime.of(12, 0))));
    }

    @Test
    void medicalRecordsRequireMatchingReferencesAndSupportHistory() throws Exception {
        Patient patient = patients.register(patient("Jamie Park"));
        Doctor doctor = doctors.register(doctor("Riley Kim"));
        long appointmentId = appointments.book(
                appointment(patient.getId(), doctor.getId(), LocalDate.now().plusDays(2), LocalTime.of(9, 0)));
        MedicalRecord draft = record(patient.getId(), doctor.getId(), appointmentId, "Seasonal allergy");
        MedicalRecord created = records.create(draft);
        assertEquals(1, records.historyForPatient(patient.getId()).size());
        assertEquals(created.getId(), records.findById(created.getId()).orElseThrow().getId());

        MedicalRecord updated = recordWithId(created, "Allergic rhinitis");
        assertTrue(records.update(updated));
        assertEquals("Allergic rhinitis", records.search(Long.toString(patient.getId()))
                .get(0).getDiagnosis());
        assertThrows(java.sql.SQLException.class, () -> records.update(
                new MedicalRecord(999, patient.getId(), null, doctor.getId(), "Missing record",
                        null, null, null, null, LocalDate.now(), null, LocalDateTime.now())));
        assertThrows(IllegalArgumentException.class, () -> records.create(
                record(patient.getId(), doctor.getId(), 999L, "Invalid link")));
        assertTrue(records.delete(created.getId()));
        assertFalse(records.findById(created.getId()).isPresent());
    }

    @Test
    void billingUsesDecimalTotalsAndTracksPartialPayments() throws Exception {
        Patient patient = patients.register(patient("Casey Brown"));
        Doctor doctor = doctors.register(doctor("Quinn Adams"));
        long appointmentId = appointments.book(
                appointment(patient.getId(), doctor.getId(), LocalDate.now().plusDays(3), LocalTime.of(13, 0)));

        Bill bill = billing.createBill(patient.getId(), appointmentId,
                new BigDecimal("125.25"), new BigDecimal("10.00"),
                new BigDecimal("5.25"), new BigDecimal("0.00"));
        assertEquals(new BigDecimal("130.00"), bill.getTotalAmount());
        billing.recordPayment(bill.getId(), new BigDecimal("30.00"), "Cash", null);
        Bill partial = billing.search(Long.toString(bill.getId())).get(0).getBill();
        assertEquals(PaymentStatus.PARTIALLY_PAID, partial.getPaymentStatus());
        assertEquals(new BigDecimal("100.00"), billing.search(Long.toString(bill.getId()))
                .get(0).getBalance());
        assertThrows(IllegalArgumentException.class, () -> billing.recordPayment(
                bill.getId(), new BigDecimal("101.00"), "Cash", null));
        assertEquals(new BigDecimal("100.00"), billing.search(Long.toString(bill.getId()))
                .get(0).getBalance(), "A rejected payment must leave the bill balance unchanged.");
        assertThrows(IllegalArgumentException.class, () -> billing.recordPayment(
                bill.getId(), BigDecimal.ZERO, "Cash", null));
        assertThrows(IllegalArgumentException.class, () -> billing.recordPayment(
                bill.getId(), new BigDecimal("-1.00"), "Cash", null));
        billing.recordPayment(bill.getId(), new BigDecimal("100.00"), "Card", "TX-1");
        assertEquals(PaymentStatus.PAID,
                billing.findById(bill.getId()).orElseThrow().getPaymentStatus());
        assertEquals(2, billing.paymentsForBill(bill.getId()).size());
        assertThrows(java.sql.SQLException.class, () -> billing.createBill(patient.getId(),
                appointmentId, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));

        Bill maximum = billing.createBill(patient.getId(), null, new BigDecimal("99999999.99"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        assertEquals(new BigDecimal("99999999.99"), maximum.getTotalAmount());
        assertThrows(IllegalArgumentException.class, () -> billing.createBill(patient.getId(), null,
                new BigDecimal("80000000.00"), new BigDecimal("30000000.00"),
                BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    void completePatientToPaymentWorkflowPersistsSharedIds() throws Exception {
        Patient patient = patients.register(patient("Alex Doe"));
        Doctor doctor = doctors.register(doctor("Sam Rivera"));
        long appointmentId = appointments.book(
                appointment(patient.getId(), doctor.getId(), LocalDate.now().plusDays(1), LocalTime.of(14, 30)));
        MedicalRecord record = records.create(record(patient.getId(), doctor.getId(),
                appointmentId, "Routine follow-up"));
        Bill bill = billing.createBill(patient.getId(), appointmentId,
                new BigDecimal("85.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        billing.recordPayment(bill.getId(), new BigDecimal("85.00"), "Card", "DEMO-1001");

        assertEquals(patient.getId(), appointments.findById(appointmentId).orElseThrow().getPatientId());
        assertEquals(appointmentId, records.findById(record.getId()).orElseThrow().getAppointmentId());
        assertEquals(appointmentId, billing.findById(bill.getId()).orElseThrow().getAppointmentId());
        assertEquals(PaymentStatus.PAID, billing.findById(bill.getId()).orElseThrow().getPaymentStatus());
    }

    @Test
    void dashboardSnapshotReflectsSharedDemoRepositoriesAndValidatesRange() throws Exception {
        Patient patient = patients.register(patient("Dashboard Patient"));
        Doctor doctor = doctors.register(doctor("Dashboard Doctor"));
        long appointmentId = appointments.book(appointment(patient.getId(), doctor.getId(),
                LocalDate.now().plusDays(1), LocalTime.of(14, 0)));
        billing.createBill(patient.getId(), appointmentId, new BigDecimal("85.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        DashboardSnapshot snapshot = store.load(30);
        assertEquals(1, snapshot.getPatientCount());
        assertEquals(1, snapshot.getDoctorCount());
        assertEquals(1, snapshot.getPendingAppointments());
        assertEquals(1, snapshot.getPendingBills());
        assertEquals(new BigDecimal("0.00"), snapshot.getTotalRevenue().setScale(2));
        assertEquals(new BigDecimal("85.00"), snapshot.getOutstandingBalance());
        assertEquals(1, snapshot.getRecentAppointments().size());

        billing.recordPayment(billing.search("").get(0).getBill().getId(),
                new BigDecimal("25.00"), "Cash", null);
        snapshot = store.load(30);
        assertEquals(new BigDecimal("25.00"), snapshot.getTotalRevenue());
        assertEquals(new BigDecimal("60.00"), snapshot.getOutstandingBalance());

        appointments.updateStatus(appointmentId, AppointmentStatus.COMPLETED);
        snapshot = store.load(30);
        assertEquals(0, snapshot.getPendingAppointments());
        assertEquals(1, snapshot.getCompletedAppointments());
        assertThrows(IllegalArgumentException.class, () -> store.load(14));
    }

    private Patient patient(String name) {
        return new Patient(0, name, LocalDate.of(1990, 5, 10), "Other", "555-0101",
                "test@example.com", "Demo address", "O+", "555-0102", null);
    }

    private Doctor doctor(String name) {
        return new Doctor(0, name, "Other", "General Medicine", "MD", 5,
                "555-0110", "doctor@example.com", new BigDecimal("85.00"),
                true, "General", null);
    }

    private Appointment appointment(long patientId, long doctorId, LocalDate date, LocalTime time) {
        return new Appointment(0, patientId, doctorId, date, time, 30, "Consultation",
                AppointmentStatus.SCHEDULED, LocalDateTime.now());
    }

    private MedicalRecord record(long patientId, long doctorId, Long appointmentId, String diagnosis) {
        return new MedicalRecord(0, patientId, appointmentId, doctorId, diagnosis,
                "Mild symptoms", "Observation", "Rest and fluids", null,
                LocalDate.now(), null, LocalDateTime.now());
    }

    private MedicalRecord recordWithId(MedicalRecord record, String diagnosis) {
        return new MedicalRecord(record.getId(), record.getPatientId(), record.getAppointmentId(),
                record.getDoctorId(), diagnosis, record.getSymptoms(), record.getTreatmentDetails(),
                record.getPrescription(), record.getMedicalNotes(), record.getRecordDate(),
                record.getFollowUpDate(), record.getCreatedAt());
    }
}
