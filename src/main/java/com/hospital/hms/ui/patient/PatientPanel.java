package com.hospital.hms.ui.patient;

import com.hospital.hms.model.Patient;
import com.hospital.hms.model.MedicalRecord;
import com.hospital.hms.model.AppointmentSummary;
import com.hospital.hms.model.BillSummary;
import com.hospital.hms.service.AppointmentService;
import com.hospital.hms.service.BillingService;
import com.hospital.hms.service.MedicalRecordService;
import com.hospital.hms.service.PatientService;
import com.hospital.hms.ui.IconFactory;
import com.hospital.hms.ui.components.ModernButton;
import com.hospital.hms.ui.components.RoundedPanel;
import com.hospital.hms.ui.components.DataModeBadge;
import com.hospital.hms.ui.components.ModernTable;
import com.hospital.hms.ui.components.ModernTextField;
import com.hospital.hms.ui.components.SearchField;
import com.hospital.hms.ui.medicalrecord.PatientHistoryDialog;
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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

public final class PatientPanel {
    private final PatientService service;
    private final MedicalRecordService recordService;
    private final AppointmentService appointmentService;
    private final BillingService billingService;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Full Name", "Date of Birth", "Phone", "Email", "Blood Group"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new ModernTable(tableModel);
    private final JTextField searchField = new SearchField("Search patients");
    private final JLabel countLabel = new JLabel("Loading patients...");
    private final Timer searchTimer;
    private List<Patient> patients = new ArrayList<>();
    private boolean loading;
    private boolean reloadRequested;

    public PatientPanel(PatientService service) {
        this(service, null, null, null);
    }

    public PatientPanel(PatientService service, MedicalRecordService recordService) {
        this(service, recordService, null, null);
    }

    public PatientPanel(PatientService service, MedicalRecordService recordService,
                        AppointmentService appointmentService, BillingService billingService) {
        this.service = service;
        this.recordService = recordService;
        this.appointmentService = appointmentService;
        this.billingService = billingService;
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
        editPatient(null);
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
        JLabel title = new JLabel("Patients");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT);
        JLabel description = new JLabel("Register and maintain patient records.");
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
        searchField.setPreferredSize(new Dimension(210, 38));
        searchField.setToolTipText("Search by patient ID, name, phone or email");
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { scheduleSearch(); }
            @Override public void removeUpdate(DocumentEvent e) { scheduleSearch(); }
            @Override public void changedUpdate(DocumentEvent e) { scheduleSearch(); }
        });
        actions.add(searchField);
        ModernButton add = new ModernButton("Add Patient", UITheme.BLUE, UITheme.BLUE_DARK, 10);
        add.setIcon(IconFactory.plus(16, Color.WHITE));
        add.addActionListener(e -> editPatient(null));
        actions.add(add);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel createTableCard() {
        RoundedPanel card = new RoundedPanel(14);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        card.setLayout(new BorderLayout(0, 12));

        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setOpaque(false);
        JLabel heading = new JLabel("Patient Directory");
        heading.setFont(UITheme.FONT_MEDIUM);
        heading.setForeground(UITheme.TEXT);
        countLabel.setFont(UITheme.FONT_REGULAR);
        countLabel.setForeground(UITheme.MUTED);
        tableHeader.add(heading, BorderLayout.WEST);
        tableHeader.add(countLabel, BorderLayout.EAST);
        card.add(tableHeader, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton view = actionButton("View Details", "View patient details",
                () -> withSelectedPatient(this::showDetails));
        JButton edit = actionButton("Edit", "Edit selected patient",
                () -> withSelectedPatient(this::editPatient));
        JButton delete = actionButton("Delete", "Delete selected patient",
                () -> withSelectedPatient(this::confirmDelete));
        footer.add(view);
        footer.add(edit);
        if (recordService != null || appointmentService != null || billingService != null) {
            JButton history = ModernButton.secondary("History");
            history.setToolTipText("View patient appointments, medical, and billing history");
            history.addActionListener(e -> withSelectedPatient(patient ->
                    showHistoryMenu((java.awt.Component) e.getSource(), patient)));
            footer.add(history);
        }
        footer.add(delete);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JButton actionButton(String text, String tooltip, Runnable action) {
        JButton button = ModernButton.secondary(text);
        button.setToolTipText(tooltip);
        button.setForeground(UITheme.BLUE_DARK);
        button.setBackground(UITheme.WHITE);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)));
        button.addActionListener(e -> action.run());
        return button;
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
        new SwingWorker<List<Patient>, Void>() {
            @Override protected List<Patient> doInBackground() throws SQLException {
                return service.search(query);
            }

            @Override protected void done() {
                loading = false;
                try {
                    patients = get();
                    tableModel.setRowCount(0);
                    for (Patient patient : patients) {
                        tableModel.addRow(new Object[]{patient.getId(), patient.getFullName(),
                                DateInput.formatDateOfBirth(patient.getDateOfBirth()),
                                patient.getPhone(), patient.getEmail(), patient.getBloodGroup()});
                    }
                    countLabel.setText(patients.size() + " patient(s)");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Patient search was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                } finally {
                    if (reloadRequested) refresh();
                }
            }
        }.execute();
    }

    private void editPatient(Patient existing) {
        JTextField name = new ModernTextField(existing == null ? "" : existing.getFullName(), 24);
        DateOfBirthField birthDate =
                new DateOfBirthField(existing == null ? null : existing.getDateOfBirth());
        JTextField gender = new ModernTextField(existing == null ? "" : nullToEmpty(existing.getGender()), 24);
        JTextField phone = new ModernTextField(existing == null ? "" : nullToEmpty(existing.getPhone()), 24);
        JTextField email = new ModernTextField(existing == null ? "" : nullToEmpty(existing.getEmail()), 24);
        JTextField address = new ModernTextField(existing == null ? "" : nullToEmpty(existing.getAddress()), 24);
        JTextField bloodGroup = new ModernTextField(
                existing == null ? "" : nullToEmpty(existing.getBloodGroup()), 24);
        JTextField emergency = new ModernTextField(
                existing == null ? "" : nullToEmpty(existing.getEmergencyContact()), 24);
        List<JComponent> fields = List.of(name, birthDate, gender, phone, email, address, bloodGroup, emergency);
        JPanel form = new JPanel(new GridBagLayout());
        String[] labels = {"Full name", "Date of birth (DD-MM-YYYY, optional)", "Gender", "Phone",
                "Email", "Address", "Blood group", "Emergency contact"};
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
            form.add(fields.get(i), c);
        }
        int result = JOptionPane.showConfirmDialog(null, form,
                existing == null ? "Register Patient" : "Edit Patient",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        Patient submitted;
        try {
            LocalDate parsedDate = DateInput.parseOptionalDateOfBirth(birthDate.getText());
            submitted = new Patient(existing == null ? 0 : existing.getId(), name.getText(),
                    parsedDate, gender.getText(), phone.getText(), email.getText(), address.getText(),
                    bloodGroup.getText(), emergency.getText(),
                    existing == null ? null : existing.getCreatedAt());
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                if (existing == null) service.register(submitted);
                else service.update(submitted);
                return null;
            }

            @Override protected void done() {
                try {
                    get();
                    refresh();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Patient save was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void confirmDelete(Patient patient) {
        int choice = JOptionPane.showConfirmDialog(null,
                "Delete patient " + patient.getFullName() + "?",
                "Confirm Patient Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws SQLException {
                return service.delete(patient.getId());
            }

            @Override protected void done() {
                try {
                    if (!get()) showError("The patient no longer exists.");
                    refresh();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Patient deletion was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void showDetails(Patient patient) {
        String details = "Patient ID: " + patient.getId()
                + "\nName: " + patient.getFullName()
                + "\nDate of birth: " + display(DateInput.formatDateOfBirth(patient.getDateOfBirth()))
                + "\nGender: " + display(patient.getGender())
                + "\nPhone: " + display(patient.getPhone())
                + "\nEmail: " + display(patient.getEmail())
                + "\nAddress: " + display(patient.getAddress())
                + "\nBlood group: " + display(patient.getBloodGroup())
                + "\nEmergency contact: " + display(patient.getEmergencyContact())
                + "\n\nMedical history is available in the Medical Records module.";
        JOptionPane.showMessageDialog(null, details, "Patient Profile", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showHistoryMenu(java.awt.Component anchor, Patient patient) {
        JPopupMenu menu = new JPopupMenu();
        if (appointmentService != null) {
            JMenuItem appointmentsItem = new JMenuItem("Appointment history");
            appointmentsItem.addActionListener(e -> showAppointmentHistory(patient));
            menu.add(appointmentsItem);
        }
        if (recordService != null) {
            JMenuItem recordsItem = new JMenuItem("Medical history");
            recordsItem.addActionListener(e -> showMedicalHistory(patient));
            menu.add(recordsItem);
        }
        if (billingService != null) {
            JMenuItem billingItem = new JMenuItem("Billing history");
            billingItem.addActionListener(e -> showBillingHistory(patient));
            menu.add(billingItem);
        }
        menu.show(anchor, 0, anchor.getHeight());
    }

    private void showMedicalHistory(Patient patient) {
        new SwingWorker<List<MedicalRecord>, Void>() {
            @Override protected List<MedicalRecord> doInBackground() throws SQLException {
                return recordService.historyForPatient(patient.getId());
            }

            @Override protected void done() {
                try {
                    PatientHistoryDialog.show(patient.getId(), get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Patient history search was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void showAppointmentHistory(Patient patient) {
        new SwingWorker<List<AppointmentSummary>, Void>() {
            @Override protected List<AppointmentSummary> doInBackground() throws SQLException {
                return appointmentService.search(Long.toString(patient.getId()), null).stream()
                        .filter(summary -> summary.getAppointment().getPatientId() == patient.getId())
                        .toList();
            }

            @Override protected void done() {
                try {
                    List<AppointmentSummary> history = get();
                    StringBuilder text = new StringBuilder("Appointment history for ")
                            .append(patient.getFullName()).append("\n\n");
                    if (history.isEmpty()) text.append("No appointments found.");
                    for (AppointmentSummary summary : history) {
                        text.append(summary.getAppointment().getDate()).append(" · ")
                                .append(summary.getAppointment().getTime()).append(" · ")
                                .append(summary.getDoctorName()).append(" · ")
                                .append(summary.getAppointment().getStatus().getLabel()).append('\n');
                    }
                    JOptionPane.showMessageDialog(null, text.toString(),
                            "Patient Appointment History", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Appointment history search was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void showBillingHistory(Patient patient) {
        new SwingWorker<List<BillSummary>, Void>() {
            @Override protected List<BillSummary> doInBackground() throws SQLException {
                return billingService.search(Long.toString(patient.getId())).stream()
                        .filter(summary -> summary.getBill().getPatientId() == patient.getId())
                        .toList();
            }

            @Override protected void done() {
                try {
                    List<BillSummary> history = get();
                    StringBuilder text = new StringBuilder("Billing history for ")
                            .append(patient.getFullName()).append("\n\n");
                    if (history.isEmpty()) text.append("No bills found.");
                    for (BillSummary summary : history) {
                        text.append("Bill #").append(summary.getBill().getId()).append(" · ")
                                .append(summary.getBill().getBillDate().toLocalDate()).append(" · Total ")
                                .append(summary.getBill().getTotalAmount()).append(" · Paid ")
                                .append(summary.getAmountPaid()).append(" · Balance ")
                                .append(summary.getBalance()).append(" · ")
                                .append(summary.getBill().getPaymentStatus().getLabel()).append('\n');
                    }
                    JOptionPane.showMessageDialog(null, text.toString(),
                            "Patient Billing History", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Billing history search was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void withSelectedPatient(java.util.function.Consumer<Patient> action) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            showError("Select a patient first.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        long id = ((Number) tableModel.getValueAt(modelRow, 0)).longValue();
        patients.stream().filter(patient -> patient.getId() == id).findFirst().ifPresent(action);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(null, message, "Patient Management", JOptionPane.ERROR_MESSAGE);
    }

    private String messageFor(Throwable cause) {
        if (cause instanceof IllegalArgumentException) return cause.getMessage();
        if (cause instanceof SQLException sql && sql.getSQLState() != null
                && sql.getSQLState().startsWith("23")) {
            return "This patient is referenced by other records and cannot be deleted.";
        }
        return "Patient operation failed: " + cause.getMessage();
    }

    private String nullToEmpty(String value) { return value == null ? "" : value; }
    private String display(Object value) { return value == null ? "Not provided" : value.toString(); }
}
