package com.hospital.hms.ui.medicalrecord;

import com.hospital.hms.model.Doctor;
import com.hospital.hms.model.MedicalRecord;
import com.hospital.hms.model.Patient;
import com.hospital.hms.service.DoctorService;
import com.hospital.hms.service.MedicalRecordService;
import com.hospital.hms.service.PatientService;
import com.hospital.hms.ui.IconFactory;
import com.hospital.hms.ui.components.ModernButton;
import com.hospital.hms.ui.components.RoundedPanel;
import com.hospital.hms.ui.components.DataModeBadge;
import com.hospital.hms.ui.components.ModernTable;
import com.hospital.hms.ui.components.ModernTextField;
import com.hospital.hms.ui.components.SearchField;
import com.hospital.hms.ui.theme.UITheme;
import com.hospital.hms.util.DateInput;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

public final class MedicalRecordPanel {
    private final MedicalRecordService recordService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Record ID", "Patient ID", "Doctor ID", "Appointment ID", "Record Date", "Diagnosis"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new ModernTable(tableModel);
    private final JTextField searchField = new SearchField("Search records");
    private final JLabel countLabel = new JLabel("Loading records...");
    private final Timer searchTimer;
    private List<MedicalRecord> records = new ArrayList<>();
    private boolean loading;
    private boolean reloadRequested;

    public MedicalRecordPanel(MedicalRecordService recordService,
                              PatientService patientService, DoctorService doctorService) {
        this.recordService = recordService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        searchTimer = new Timer(250, e -> refresh());
        searchTimer.setRepeats(false);
    }

    public JPanel createView() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UITheme.CANVAS);
        root.setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        root.add(createHeader(), BorderLayout.NORTH);
        root.add(createTableCard(), BorderLayout.CENTER);
        refresh();
        return root;
    }

    public void openCreateForm() {
        editRecord(null);
    }

    public void searchFor(String query) {
        searchField.setText(query);
        searchTimer.restart();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 12));
        header.setOpaque(false);
        JPanel titleBlock = new JPanel(new BorderLayout(0, 4));
        titleBlock.setOpaque(false);
        JLabel title = new JLabel("Medical Records");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT);
        JLabel description = new JLabel("Search patient histories and maintain clinical records.");
        description.setFont(UITheme.FONT_REGULAR);
        description.setForeground(UITheme.MUTED);
        JPanel descriptionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        descriptionRow.setOpaque(false);
        descriptionRow.add(description);
        descriptionRow.add(DataModeBadge.create());
        titleBlock.add(title, BorderLayout.NORTH);
        titleBlock.add(descriptionRow, BorderLayout.SOUTH);
        header.add(titleBlock, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        searchField.setPreferredSize(new Dimension(220, 38));
        searchField.setToolTipText("Search by record ID or patient ID only");
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { scheduleSearch(); }
            @Override public void removeUpdate(DocumentEvent e) { scheduleSearch(); }
            @Override public void changedUpdate(DocumentEvent e) { scheduleSearch(); }
        });
        ModernButton add = new ModernButton("Add Record", UITheme.BLUE, UITheme.BLUE_DARK, 10);
        add.setIcon(IconFactory.plus(16, Color.WHITE));
        add.addActionListener(e -> editRecord(null));
        actions.add(searchField);
        actions.add(add);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel createTableCard() {
        RoundedPanel card = new RoundedPanel(14);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        card.setLayout(new BorderLayout(0, 12));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel title = new JLabel("Clinical History");
        title.setFont(UITheme.FONT_MEDIUM);
        title.setForeground(UITheme.TEXT);
        countLabel.setFont(UITheme.FONT_REGULAR);
        countLabel.setForeground(UITheme.MUTED);
        heading.add(title, BorderLayout.WEST);
        heading.add(countLabel, BorderLayout.EAST);
        card.add(heading, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(actionButton("Patient History", () -> withSelected(record -> showPatientHistory(record.getPatientId()))));
        actions.add(actionButton("View Details", () -> withSelected(this::showDetails)));
        actions.add(actionButton("Edit", () -> withSelected(this::editRecord)));
        actions.add(actionButton("Delete", () -> withSelected(this::confirmDelete)));
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JButton actionButton(String text, Runnable action) {
        JButton button = ModernButton.secondary(text);
        button.addActionListener(e -> action.run());
        return button;
    }

    private void confirmDelete(MedicalRecord record) {
        int choice = JOptionPane.showConfirmDialog(null,
                "Delete medical record #" + record.getId() + "? This cannot be undone.",
                "Confirm Medical Record Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws SQLException {
                return recordService.delete(record.getId());
            }

            @Override protected void done() {
                try {
                    if (!get()) showError("The medical record no longer exists.");
                    refresh();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Medical record deletion was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void scheduleSearch() {
        searchTimer.restart();
    }

    private void refresh() {
        if (loading) {
            reloadRequested = true;
            return;
        }
        loading = true;
        reloadRequested = false;
        String query = searchField.getText().trim();
        countLabel.setText("Loading...");
        new SwingWorker<List<MedicalRecord>, Void>() {
            @Override protected List<MedicalRecord> doInBackground() throws SQLException {
                return recordService.search(query);
            }

            @Override protected void done() {
                loading = false;
                try {
                    showRecords(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Medical record search was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                } finally {
                    if (reloadRequested) refresh();
                }
            }
        }.execute();
    }

    private void showRecords(List<MedicalRecord> newRecords) {
        records = newRecords;
        tableModel.setRowCount(0);
        for (MedicalRecord record : records) {
            tableModel.addRow(new Object[]{record.getId(), record.getPatientId(), record.getDoctorId(),
                    record.getAppointmentId() == null ? "" : record.getAppointmentId(),
                    record.getRecordDate(), record.getDiagnosis()});
        }
        countLabel.setText(records.size() + " record(s)");
    }

    private void editRecord(MedicalRecord existing) {
        new SwingWorker<ReferenceData, Void>() {
            @Override protected ReferenceData doInBackground() throws SQLException {
                return new ReferenceData(patientService.search(""), doctorService.search("", ""));
            }

            @Override protected void done() {
                try {
                    showRecordForm(existing, get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Loading patient and doctor lists was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void showRecordForm(MedicalRecord existing, ReferenceData data) {
        JComboBox<Patient> patientBox = new JComboBox<>(data.patients().toArray(Patient[]::new));
        patientBox.setRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String label = value instanceof Patient patient
                        ? patient.getId() + " · " + patient.getFullName()
                        : "Select patient";
                return super.getListCellRendererComponent(list, label, index, selected, focus);
            }
        });
        JComboBox<Doctor> doctorBox = new JComboBox<>(data.doctors().toArray(Doctor[]::new));
        doctorBox.setRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String label = value instanceof Doctor doctor
                        ? doctor.getId() + " · " + doctor.getFullName()
                        : "Select doctor";
                return super.getListCellRendererComponent(list, label, index, selected, focus);
            }
        });
        JTextField appointmentId = new ModernTextField(existing == null || existing.getAppointmentId() == null
                ? "" : existing.getAppointmentId().toString(), 20);
        JTextField recordDate = new ModernTextField(existing == null
                ? LocalDate.now().toString() : existing.getRecordDate().toString(), 20);
        JTextField followUpDate = new ModernTextField(existing == null || existing.getFollowUpDate() == null
                ? "" : existing.getFollowUpDate().toString(), 20);
        JTextArea diagnosis = textArea(existing == null ? "" : existing.getDiagnosis(), 3);
        JTextArea symptoms = textArea(existing == null ? "" : nullToEmpty(existing.getSymptoms()), 3);
        JTextArea treatment = textArea(existing == null ? "" : nullToEmpty(existing.getTreatmentDetails()), 3);
        JTextArea prescription = textArea(existing == null ? "" : nullToEmpty(existing.getPrescription()), 3);
        JTextArea notes = textArea(existing == null ? "" : nullToEmpty(existing.getMedicalNotes()), 3);

        if (existing != null) {
            selectPatient(patientBox, existing.getPatientId());
            selectDoctor(doctorBox, existing.getDoctorId());
        }

        JPanel form = new JPanel(new GridBagLayout());
        List<JComponent> fields = List.of(patientBox, doctorBox, appointmentId, recordDate, followUpDate,
                diagnosis, symptoms, treatment, prescription, notes);
        String[] labels = {"Patient", "Doctor", "Appointment ID (optional)", "Record date (YYYY-MM-DD)",
                "Follow-up date (optional)", "Diagnosis", "Symptoms", "Treatment", "Prescription", "Notes"};
        for (int i = 0; i < fields.size(); i++) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = i;
            c.insets = new Insets(5, 5, 5, 10);
            c.anchor = GridBagConstraints.LINE_END;
            form.add(new JLabel(labels[i] + ":"), c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.anchor = GridBagConstraints.LINE_START;
            if (fields.get(i) instanceof JTextArea area) {
                form.add(new JScrollPane(area), c);
            } else {
                form.add(fields.get(i), c);
            }
        }
        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setPreferredSize(new Dimension(650, 520));
        int result = JOptionPane.showConfirmDialog(null, formScroll,
                existing == null ? "Create Medical Record" : "Edit Medical Record",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        try {
            Patient patient = (Patient) patientBox.getSelectedItem();
            Doctor doctor = (Doctor) doctorBox.getSelectedItem();
            if (patient == null || doctor == null) {
                showError("Select an existing patient and doctor.");
                return;
            }
            String appointmentText = appointmentId.getText().trim();
            Long appointment = appointmentText.isEmpty() ? null : Long.valueOf(appointmentText);
            LocalDate createdOn = DateInput.parseRequiredIsoDate(recordDate.getText(), "Record date");
            String followUpText = followUpDate.getText().trim();
            LocalDate followUp = DateInput.parseOptionalIsoDate(followUpText, "Follow-up date");
            MedicalRecord record = new MedicalRecord(existing == null ? 0 : existing.getId(),
                    patient.getId(), appointment, doctor.getId(), diagnosis.getText().trim(),
                    symptoms.getText().trim(), treatment.getText().trim(),
                    prescription.getText().trim(), notes.getText().trim(), createdOn, followUp,
                    existing == null ? LocalDateTime.now() : existing.getCreatedAt());
            save(record, existing == null);
        } catch (NumberFormatException | java.time.format.DateTimeParseException e) {
            showError("Enter a valid appointment ID and date.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    private JTextArea textArea(String value, int rows) {
        JTextArea area = new JTextArea(value, rows, 28);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    private void save(MedicalRecord record, boolean create) {
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                if (create) recordService.create(record);
                else recordService.update(record);
                return null;
            }

            @Override protected void done() {
                try {
                    get();
                    refresh();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Medical record save was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void showPatientHistory(long patientId) {
        new SwingWorker<List<MedicalRecord>, Void>() {
            @Override protected List<MedicalRecord> doInBackground() throws SQLException {
                return recordService.historyForPatient(patientId);
            }

            @Override protected void done() {
                try {
                    PatientHistoryDialog.show(patientId, get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Patient history search was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void showDetails(MedicalRecord record) {
        String details = "Record ID: " + record.getId()
                + "\nPatient ID: " + record.getPatientId()
                + "\nDoctor ID: " + record.getDoctorId()
                + "\nAppointment ID: " + (record.getAppointmentId() == null ? "Not linked" : record.getAppointmentId())
                + "\nRecord date: " + record.getRecordDate()
                + "\nFollow-up date: " + display(record.getFollowUpDate())
                + "\n\nDiagnosis:\n" + record.getDiagnosis()
                + "\n\nSymptoms:\n" + display(record.getSymptoms())
                + "\n\nTreatment:\n" + display(record.getTreatmentDetails())
                + "\n\nPrescription:\n" + display(record.getPrescription())
                + "\n\nNotes:\n" + display(record.getMedicalNotes());
        JTextArea area = textArea(details, 20);
        area.setEditable(false);
        JOptionPane.showMessageDialog(null, new JScrollPane(area), "Medical Record",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void selectPatient(JComboBox<Patient> combo, long id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getId() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectDoctor(JComboBox<Doctor> combo, long id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getId() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void withSelected(java.util.function.Consumer<MedicalRecord> action) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            showError("Select a medical record first.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        long id = ((Number) tableModel.getValueAt(modelRow, 0)).longValue();
        records.stream().filter(record -> record.getId() == id).findFirst().ifPresent(action);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(null, message, "Medical Records", JOptionPane.ERROR_MESSAGE);
    }

    private String messageFor(Throwable cause) {
        if (cause instanceof IllegalArgumentException) return cause.getMessage();
        if (cause instanceof SQLException sql && sql.getSQLState() != null
                && sql.getSQLState().startsWith("23")) {
            return "The selected patient, doctor or appointment reference is invalid.";
        }
        return "Medical record operation failed: " + cause.getMessage();
    }

    private String nullToEmpty(String value) { return value == null ? "" : value; }
    private String display(Object value) { return value == null ? "Not provided" : value.toString(); }

    private record ReferenceData(List<Patient> patients, List<Doctor> doctors) {}
}
