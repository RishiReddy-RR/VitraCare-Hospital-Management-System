package com.hospital.hms.dao;

import com.hospital.hms.model.Appointment;
import com.hospital.hms.model.AppointmentStatus;
import com.hospital.hms.model.AppointmentSummary;
import com.hospital.hms.model.Bill;
import com.hospital.hms.model.BillSummary;
import com.hospital.hms.model.Doctor;
import com.hospital.hms.model.DashboardSnapshot;
import com.hospital.hms.model.MedicalRecord;
import com.hospital.hms.model.Patient;
import com.hospital.hms.model.Payment;
import com.hospital.hms.model.PaymentStatus;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.EnumMap;
import java.util.concurrent.atomic.AtomicLong;

public final class DemoHospitalStore implements DashboardDAO {
    private final Map<Long, Patient> patients = new LinkedHashMap<>();
    private final Map<Long, Doctor> doctors = new LinkedHashMap<>();
    private final Map<Long, Appointment> appointments = new LinkedHashMap<>();
    private final Map<Long, MedicalRecord> records = new LinkedHashMap<>();
    private final Map<Long, Bill> bills = new LinkedHashMap<>();
    private final Map<Long, Payment> payments = new LinkedHashMap<>();
    private final AtomicLong patientIds = new AtomicLong();
    private final AtomicLong doctorIds = new AtomicLong();
    private final AtomicLong appointmentIds = new AtomicLong();
    private final AtomicLong recordIds = new AtomicLong();
    private final AtomicLong billIds = new AtomicLong();
    private final AtomicLong paymentIds = new AtomicLong();

    public PatientDAO patients() { return new Patients(); }
    public DoctorDAO doctors() { return new Doctors(); }
    public AppointmentDAO appointments() { return new Appointments(); }
    public MedicalRecordDAO medicalRecords() { return new Records(); }
    public BillingDAO billing() { return new Billing(); }

    @Override
    public synchronized DashboardSnapshot load(int rangeDays) {
        if (rangeDays != 7 && rangeDays != 30 && rangeDays != 90) {
            throw new IllegalArgumentException("Dashboard range must be 7, 30 or 90 days.");
        }
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(rangeDays - 1L);
        int[] activity = new int[7];
        int[] registrations = new int[7];
        Map<AppointmentStatus, Integer> statuses = new EnumMap<>(AppointmentStatus.class);
        for (AppointmentStatus status : AppointmentStatus.values()) statuses.put(status, 0);
        int todayCount = 0;
        int pendingAppointments = 0;
        int completedAppointments = 0;
        List<AppointmentSummary> recent = new ArrayList<>();

        for (Appointment appointment : appointments.values()) {
            if (appointment.getStatus() == AppointmentStatus.SCHEDULED
                    || appointment.getStatus() == AppointmentStatus.PENDING) pendingAppointments++;
            if (appointment.getStatus() == AppointmentStatus.COMPLETED) completedAppointments++;
            if (appointment.getDate().equals(today)
                    && appointment.getStatus() != AppointmentStatus.CANCELLED) todayCount++;
            if (!appointment.getDate().isBefore(start) && !appointment.getDate().isAfter(today)) {
                int bucket = Math.min(6, (int) (ChronoUnit.DAYS.between(start, appointment.getDate())
                        * 7 / rangeDays));
                if (appointment.getStatus() != AppointmentStatus.CANCELLED) activity[bucket]++;
                statuses.merge(appointment.getStatus(), 1, Integer::sum);
            }
            Patient patient = patients.get(appointment.getPatientId());
            Doctor doctor = doctors.get(appointment.getDoctorId());
            recent.add(new AppointmentSummary(appointment,
                    patient == null ? "" : patient.getFullName(),
                    doctor == null ? "" : doctor.getFullName()));
        }
        for (Patient patient : patients.values()) {
            if (patient.getCreatedAt() == null) continue;
            LocalDate created = patient.getCreatedAt().toLocalDate();
            if (!created.isBefore(start) && !created.isAfter(today)) {
                int bucket = Math.min(6, (int) (ChronoUnit.DAYS.between(start, created)
                        * 7 / rangeDays));
                registrations[bucket]++;
            }
        }
        recent.sort(Comparator.comparing((AppointmentSummary s) -> s.getAppointment().getDate())
                .thenComparing(s -> s.getAppointment().getTime()).reversed());
        if (recent.size() > 50) recent = new ArrayList<>(recent.subList(0, 50));
        int pendingCount = countPendingBills();
        BigDecimal revenue = payments.values().stream().map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = bills.values().stream()
                .filter(bill -> bill.getPaymentStatus() == PaymentStatus.PENDING
                        || bill.getPaymentStatus() == PaymentStatus.PARTIALLY_PAID)
                .map(bill -> bill.getTotalAmount().subtract(totalPaid(bill.getId())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DashboardSnapshot(patients.size(), doctors.size(), todayCount,
                pendingAppointments, completedAppointments, pendingCount, revenue, outstanding,
                activity, registrations, statuses, recent);
    }

    private synchronized long insertPatient(Patient draft) {
        long id = patientIds.incrementAndGet();
        patients.put(id, new Patient(id, draft.getFullName(), draft.getDateOfBirth(), draft.getGender(),
                draft.getPhone(), draft.getEmail(), draft.getAddress(), draft.getBloodGroup(),
                draft.getEmergencyContact(), LocalDateTime.now()));
        return id;
    }

    private synchronized Optional<Patient> findPatient(long id) { return Optional.ofNullable(patients.get(id)); }

    private synchronized List<Patient> searchPatients(String query) {
        String text = normalize(query);
        return patients.values().stream().filter(patient ->
                        text.isEmpty() || contains(patient.getFullName(), text)
                                || contains(patient.getPhone(), text) || contains(patient.getEmail(), text)
                                || Long.toString(patient.getId()).contains(text))
                .sorted(Comparator.comparing(Patient::getFullName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private synchronized boolean updatePatient(Patient patient) {
        if (!patients.containsKey(patient.getId())) return false;
        Patient old = patients.get(patient.getId());
        patients.put(patient.getId(), new Patient(patient.getId(), patient.getFullName(),
                patient.getDateOfBirth(), patient.getGender(), patient.getPhone(), patient.getEmail(),
                patient.getAddress(), patient.getBloodGroup(), patient.getEmergencyContact(), old.getCreatedAt()));
        return true;
    }

    private synchronized boolean deletePatient(long id) throws SQLException {
        if (appointments.values().stream().anyMatch(a -> a.getPatientId() == id)
                || records.values().stream().anyMatch(r -> r.getPatientId() == id)
                || bills.values().stream().anyMatch(b -> b.getPatientId() == id)) {
            throw new SQLException("Patient is referenced by other records.", "23000");
        }
        return patients.remove(id) != null;
    }

    private synchronized long insertDoctor(Doctor draft) {
        long id = doctorIds.incrementAndGet();
        doctors.put(id, new Doctor(id, draft.getFullName(), draft.getGender(),
                draft.getSpecialization(), draft.getQualification(), draft.getExperienceYears(),
                draft.getPhone(), draft.getEmail(), draft.getConsultationFee(), draft.isAvailable(),
                draft.getDepartment(), LocalDateTime.now()));
        return id;
    }

    private synchronized Optional<Doctor> findDoctor(long id) { return Optional.ofNullable(doctors.get(id)); }

    private synchronized List<Doctor> searchDoctors(String query, String specialization) {
        String text = normalize(query);
        String specialty = normalize(specialization);
        return doctors.values().stream().filter(doctor ->
                        (text.isEmpty() || contains(doctor.getFullName(), text)
                                || contains(doctor.getSpecialization(), text)
                                || contains(doctor.getDepartment(), text)
                                || contains(doctor.getPhone(), text) || contains(doctor.getEmail(), text)
                                || Long.toString(doctor.getId()).contains(text))
                                && (specialty.isEmpty()
                                    || doctor.getSpecialization().equalsIgnoreCase(specialization.trim())))
                .sorted(Comparator.comparing(Doctor::getFullName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private synchronized boolean updateDoctor(Doctor doctor) {
        if (!doctors.containsKey(doctor.getId())) return false;
        Doctor old = doctors.get(doctor.getId());
        doctors.put(doctor.getId(), new Doctor(doctor.getId(), doctor.getFullName(), doctor.getGender(),
                doctor.getSpecialization(), doctor.getQualification(), doctor.getExperienceYears(),
                doctor.getPhone(), doctor.getEmail(), doctor.getConsultationFee(), doctor.isAvailable(),
                doctor.getDepartment(), old.getCreatedAt()));
        return true;
    }

    private synchronized boolean setDoctorAvailability(long id, boolean available) {
        Doctor old = doctors.get(id);
        if (old == null) return false;
        doctors.put(id, new Doctor(old.getId(), old.getFullName(), old.getGender(),
                old.getSpecialization(), old.getQualification(), old.getExperienceYears(),
                old.getPhone(), old.getEmail(), old.getConsultationFee(), available,
                old.getDepartment(), old.getCreatedAt()));
        return true;
    }

    private synchronized boolean deleteDoctor(long id) throws SQLException {
        if (appointments.values().stream().anyMatch(a -> a.getDoctorId() == id)
                || records.values().stream().anyMatch(r -> r.getDoctorId() == id)) {
            throw new SQLException("Doctor is referenced by other records.", "23000");
        }
        return doctors.remove(id) != null;
    }

    private synchronized long bookAppointment(Appointment draft) {
        requirePatient(draft.getPatientId());
        Doctor doctor = requireDoctor(draft.getDoctorId());
        if (!doctor.isAvailable()) throw new IllegalArgumentException("The selected doctor is unavailable.");
        requireNoConflict(draft.getPatientId(), doctor.getId(), draft.getDate(), draft.getTime(),
                draft.getDurationMinutes(), 0);
        long id = appointmentIds.incrementAndGet();
        appointments.put(id, new Appointment(id, draft.getPatientId(), draft.getDoctorId(),
                draft.getDate(), draft.getTime(), draft.getDurationMinutes(), draft.getReason(),
                draft.getStatus(), LocalDateTime.now()));
        return id;
    }

    private synchronized Optional<Appointment> findAppointment(long id) {
        return Optional.ofNullable(appointments.get(id));
    }

    private synchronized List<AppointmentSummary> searchAppointments(String query, AppointmentStatus status) {
        String text = normalize(query);
        return appointments.values().stream()
                .filter(appointment -> status == null || appointment.getStatus() == status)
                .filter(appointment -> {
                    Patient patient = patients.get(appointment.getPatientId());
                    Doctor doctor = doctors.get(appointment.getDoctorId());
                    return text.isEmpty() || Long.toString(appointment.getId()).contains(text)
                            || Long.toString(appointment.getPatientId()).contains(text)
                            || Long.toString(appointment.getDoctorId()).contains(text)
                            || contains(patient == null ? null : patient.getFullName(), text)
                            || contains(doctor == null ? null : doctor.getFullName(), text)
                            || contains(appointment.getReason(), text);
                })
                .sorted(Comparator.comparing(Appointment::getDate).reversed()
                        .thenComparing(Appointment::getTime, Comparator.reverseOrder()))
                .map(appointment -> new AppointmentSummary(appointment,
                        patients.get(appointment.getPatientId()).getFullName(),
                        doctors.get(appointment.getDoctorId()).getFullName()))
                .toList();
    }

    private synchronized boolean reschedule(long id, LocalDate date, LocalTime time, int duration) {
        Appointment old = appointments.get(id);
        if (old == null) return false;
        if (old.getStatus() == AppointmentStatus.CANCELLED || old.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalArgumentException("Only scheduled or pending appointments can be rescheduled.");
        }
        Doctor doctor = requireDoctor(old.getDoctorId());
        if (!doctor.isAvailable()) throw new IllegalArgumentException("The selected doctor is unavailable.");
        requireNoConflict(old.getPatientId(), old.getDoctorId(), date, time, duration, id);
        appointments.put(id, new Appointment(id, old.getPatientId(), old.getDoctorId(),
                date, time, duration, old.getReason(), old.getStatus(), old.getCreatedAt()));
        return true;
    }

    private synchronized boolean updateAppointmentStatus(long id, AppointmentStatus status) {
        Appointment old = appointments.get(id);
        if (old == null || (old.getStatus() != AppointmentStatus.SCHEDULED
                && old.getStatus() != AppointmentStatus.PENDING)) return false;
        appointments.put(id, new Appointment(id, old.getPatientId(), old.getDoctorId(),
                old.getDate(), old.getTime(), old.getDurationMinutes(), old.getReason(),
                status, old.getCreatedAt()));
        return true;
    }

    private synchronized int countAppointments(LocalDate date) {
        return (int) appointments.values().stream().filter(a -> a.getDate().equals(date)
                && a.getStatus() != AppointmentStatus.CANCELLED).count();
    }

    private synchronized long insertRecord(MedicalRecord draft) {
        requirePatient(draft.getPatientId());
        requireDoctor(draft.getDoctorId());
        validateAppointmentLink(draft);
        long id = recordIds.incrementAndGet();
        records.put(id, withRecordId(draft, id, LocalDateTime.now()));
        return id;
    }

    private synchronized Optional<MedicalRecord> findRecord(long id) {
        return Optional.ofNullable(records.get(id));
    }

    private synchronized List<MedicalRecord> searchRecords(String query) {
        String text = normalize(query);
        return records.values().stream().filter(record -> text.isEmpty()
                        || Long.toString(record.getId()).contains(text)
                        || Long.toString(record.getPatientId()).contains(text))
                .sorted(Comparator.comparing(MedicalRecord::getRecordDate).reversed())
                .toList();
    }

    private synchronized List<MedicalRecord> history(long patientId) {
        return records.values().stream().filter(record -> record.getPatientId() == patientId)
                .sorted(Comparator.comparing(MedicalRecord::getRecordDate).reversed())
                .toList();
    }

    private synchronized boolean updateRecord(MedicalRecord record) {
        if (!records.containsKey(record.getId())) return false;
        requirePatient(record.getPatientId());
        requireDoctor(record.getDoctorId());
        validateAppointmentLink(record);
        records.put(record.getId(), withRecordId(record, record.getId(), records.get(record.getId()).getCreatedAt()));
        return true;
    }

    private synchronized boolean deleteRecord(long id) {
        return records.remove(id) != null;
    }

    private synchronized long insertBill(Bill draft) throws SQLException {
        requirePatient(draft.getPatientId());
        if (draft.getAppointmentId() != null) {
            Appointment appointment = appointments.get(draft.getAppointmentId());
            if (appointment == null || appointment.getPatientId() != draft.getPatientId()) {
                throw new IllegalArgumentException("Appointment must belong to the selected patient.");
            }
            if (bills.values().stream().anyMatch(b -> draft.getAppointmentId().equals(b.getAppointmentId()))) {
                throw new SQLException("Appointment already has a bill.", "23000");
            }
        }
        long id = billIds.incrementAndGet();
        bills.put(id, new Bill(id, draft.getPatientId(), draft.getAppointmentId(),
                draft.getConsultationCharges(), draft.getAdditionalCharges(), draft.getDiscount(),
                draft.getTax(), draft.getTotalAmount(), PaymentStatus.PENDING, LocalDateTime.now()));
        return id;
    }

    private synchronized Optional<Bill> findBill(long id) { return Optional.ofNullable(bills.get(id)); }

    private synchronized List<BillSummary> searchBills(String query) {
        String text = normalize(query);
        return bills.values().stream().filter(bill -> {
                    Patient patient = patients.get(bill.getPatientId());
                    return text.isEmpty() || Long.toString(bill.getId()).contains(text)
                            || Long.toString(bill.getPatientId()).contains(text)
                            || contains(patient == null ? null : patient.getFullName(), text);
                })
                .sorted(Comparator.comparing(Bill::getBillDate).reversed())
                .map(bill -> new BillSummary(bill,
                        patients.get(bill.getPatientId()).getFullName(), totalPaid(bill.getId())))
                .toList();
    }

    private synchronized List<Payment> listPayments(long billId) {
        return payments.values().stream().filter(payment -> payment.getBillId() == billId)
                .sorted(Comparator.comparing(Payment::getPaidAt))
                .toList();
    }

    private synchronized long recordPayment(long billId, BigDecimal amount, String method, String reference) {
        Bill bill = bills.get(billId);
        if (bill == null) throw new IllegalArgumentException("The selected bill does not exist.");
        if (bill.getPaymentStatus() == PaymentStatus.CANCELLED) {
            throw new IllegalArgumentException("Cancelled bills cannot receive payments.");
        }
        BigDecimal newPaid = totalPaid(billId).add(amount);
        if (newPaid.compareTo(bill.getTotalAmount()) > 0) {
            throw new IllegalArgumentException("Payment exceeds the outstanding balance.");
        }
        long id = paymentIds.incrementAndGet();
        payments.put(id, new Payment(id, billId, amount, method, reference, LocalDateTime.now()));
        PaymentStatus status = newPaid.compareTo(bill.getTotalAmount()) >= 0
                ? PaymentStatus.PAID : PaymentStatus.PARTIALLY_PAID;
        bills.put(billId, withBillStatus(bill, status, bill.getBillDate()));
        return id;
    }

    private synchronized boolean cancelBill(long billId) {
        Bill bill = bills.get(billId);
        if (bill == null) return false;
        if (totalPaid(billId).signum() > 0) {
            throw new IllegalArgumentException("A bill with payments cannot be cancelled.");
        }
        if (bill.getPaymentStatus() != PaymentStatus.PENDING) return false;
        bills.put(billId, withBillStatus(bill, PaymentStatus.CANCELLED, bill.getBillDate()));
        return true;
    }

    private synchronized int countPendingBills() {
        return (int) bills.values().stream().filter(bill ->
                bill.getPaymentStatus() == PaymentStatus.PENDING
                        || bill.getPaymentStatus() == PaymentStatus.PARTIALLY_PAID).count();
    }

    private void requirePatient(long id) {
        if (!patients.containsKey(id)) throw new IllegalArgumentException("The selected patient does not exist.");
    }

    private Doctor requireDoctor(long id) {
        Doctor doctor = doctors.get(id);
        if (doctor == null) throw new IllegalArgumentException("The selected doctor does not exist.");
        return doctor;
    }

    private void requireNoConflict(long patientId, long doctorId, LocalDate date, LocalTime time,
                                   int duration, long excludeId) {
        LocalTime requestedEnd = time.plusMinutes(duration);
        Optional<Appointment> conflict = appointments.values().stream()
                .filter(existing -> existing.getId() != excludeId
                        && (existing.getDoctorId() == doctorId || existing.getPatientId() == patientId)
                        && existing.getDate().equals(date)
                        && existing.getStatus() != AppointmentStatus.CANCELLED)
                .filter(existing -> {
                    LocalTime end = existing.getTime().plusMinutes(existing.getDurationMinutes());
                    return time.isBefore(end) && existing.getTime().isBefore(requestedEnd);
                })
                .findFirst();
        if (conflict.isPresent()) {
            throw new IllegalArgumentException("The selected "
                    + (conflict.get().getDoctorId() == doctorId ? "doctor" : "patient")
                    + " already has an appointment during that time.");
        }
    }

    private void validateAppointmentLink(MedicalRecord record) {
        if (record.getAppointmentId() == null) return;
        Appointment appointment = appointments.get(record.getAppointmentId());
        if (appointment == null) throw new IllegalArgumentException("The selected appointment does not exist.");
        if (appointment.getPatientId() != record.getPatientId()
                || appointment.getDoctorId() != record.getDoctorId()) {
            throw new IllegalArgumentException("Appointment must match the selected patient and doctor.");
        }
    }

    private BigDecimal totalPaid(long billId) {
        return payments.values().stream().filter(payment -> payment.getBillId() == billId)
                .map(Payment::getAmount).reduce(new BigDecimal("0.00"), BigDecimal::add);
    }

    private MedicalRecord withRecordId(MedicalRecord r, long id, LocalDateTime created) {
        return new MedicalRecord(id, r.getPatientId(), r.getAppointmentId(), r.getDoctorId(),
                r.getDiagnosis(), r.getSymptoms(), r.getTreatmentDetails(), r.getPrescription(),
                r.getMedicalNotes(), r.getRecordDate(), r.getFollowUpDate(), created);
    }

    private Bill withBillStatus(Bill bill, PaymentStatus status, LocalDateTime billDate) {
        return new Bill(bill.getId(), bill.getPatientId(), bill.getAppointmentId(),
                bill.getConsultationCharges(), bill.getAdditionalCharges(), bill.getDiscount(),
                bill.getTax(), bill.getTotalAmount(), status, billDate);
    }

    private String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    private boolean contains(String value, String text) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(text);
    }

    private final class Patients implements PatientDAO {
        @Override public long insert(Patient patient) { return insertPatient(patient); }
        @Override public Optional<Patient> findById(long id) { return findPatient(id); }
        @Override public List<Patient> search(String query) { return searchPatients(query); }
        @Override public boolean update(Patient patient) { return updatePatient(patient); }
        @Override public boolean delete(long id) throws SQLException { return deletePatient(id); }
        @Override public int count() { synchronized (DemoHospitalStore.this) { return patients.size(); } }
    }

    private final class Doctors implements DoctorDAO {
        @Override public long insert(Doctor doctor) { return insertDoctor(doctor); }
        @Override public Optional<Doctor> findById(long id) { return findDoctor(id); }
        @Override public List<Doctor> search(String query, String specialty) {
            return searchDoctors(query, specialty);
        }
        @Override public boolean update(Doctor doctor) { return updateDoctor(doctor); }
        @Override public boolean updateAvailability(long id, boolean available) {
            return setDoctorAvailability(id, available);
        }
        @Override public boolean delete(long id) throws SQLException { return deleteDoctor(id); }
        @Override public int count() { synchronized (DemoHospitalStore.this) { return doctors.size(); } }
    }

    private final class Appointments implements AppointmentDAO {
        @Override public long book(Appointment appointment) { return bookAppointment(appointment); }
        @Override public Optional<Appointment> findById(long id) { return findAppointment(id); }
        @Override public List<AppointmentSummary> search(String query, AppointmentStatus status) {
            return searchAppointments(query, status);
        }
        @Override public boolean reschedule(long id, LocalDate date, LocalTime time, int duration) {
            return DemoHospitalStore.this.reschedule(id, date, time, duration);
        }
        @Override public boolean updateStatus(long id, AppointmentStatus status) {
            return updateAppointmentStatus(id, status);
        }
        @Override public int countOn(LocalDate date) { return countAppointments(date); }
    }

    private final class Records implements MedicalRecordDAO {
        @Override public long insert(MedicalRecord record) { return insertRecord(record); }
        @Override public Optional<MedicalRecord> findById(long id) { return findRecord(id); }
        @Override public List<MedicalRecord> search(String query) { return searchRecords(query); }
        @Override public List<MedicalRecord> historyForPatient(long patientId) { return history(patientId); }
        @Override public boolean update(MedicalRecord record) { return updateRecord(record); }
        @Override public boolean delete(long id) { return deleteRecord(id); }
        @Override public int count() { synchronized (DemoHospitalStore.this) { return records.size(); } }
    }

    private final class Billing implements BillingDAO {
        @Override public long insert(Bill bill) throws SQLException { return insertBill(bill); }
        @Override public Optional<Bill> findById(long id) { return findBill(id); }
        @Override public List<BillSummary> search(String query) { return searchBills(query); }
        @Override public List<Payment> paymentsForBill(long billId) { return listPayments(billId); }
        @Override public long recordPayment(long billId, BigDecimal amount, String method, String reference) {
            return DemoHospitalStore.this.recordPayment(billId, amount, method, reference);
        }
        @Override public boolean cancel(long billId) { return cancelBill(billId); }
        @Override public int countPending() { return countPendingBills(); }
    }
}
