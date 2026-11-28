package com.hospital.hms.ui.doctor;

import com.hospital.hms.model.Doctor;
import com.hospital.hms.model.AppointmentSummary;
import com.hospital.hms.service.DoctorService;
import com.hospital.hms.service.AppointmentService;
import com.hospital.hms.ui.IconFactory;
import com.hospital.hms.ui.components.ModernButton;
import com.hospital.hms.ui.components.RoundedPanel;
import com.hospital.hms.ui.components.DataModeBadge;
import com.hospital.hms.ui.components.ModernTable;
import com.hospital.hms.ui.components.ModernTextField;
import com.hospital.hms.ui.components.SearchField;
import com.hospital.hms.ui.theme.UITheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

public final class DoctorPanel {
    private final DoctorService service;
    private final AppointmentService appointmentService;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Doctor", "Specialization", "Department", "Phone", "Fee", "Available"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new ModernTable(tableModel);
    private final JTextField searchField = new SearchField("Search doctors");
    private final JComboBox<String> specializationFilter = new JComboBox<>(
            new String[]{"All specialties", "Cardiology", "Dermatology", "Neurology",
                    "Orthopedics", "Pediatrics", "General Medicine"});
    private final JLabel countLabel = new JLabel("Loading doctors...");
    private final Timer searchTimer;
    private List<Doctor> doctors = new ArrayList<>();
    private boolean loading;
    private boolean reloadRequested;

    public DoctorPanel(DoctorService service) {
        this(service, null);
    }

    public DoctorPanel(DoctorService service, AppointmentService appointmentService) {
        this.service = service;
        this.appointmentService = appointmentService;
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
        editDoctor(null);
    }

    public void searchFor(String query) {
        specializationFilter.setSelectedIndex(0);
        searchField.setText(query);
        searchTimer.restart();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 12));
        header.setOpaque(false);
        JPanel titleBlock = new JPanel(new BorderLayout(0, 4));
        titleBlock.setOpaque(false);
        JLabel title = new JLabel("Doctors");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT);
        JLabel description = new JLabel("Manage doctor profiles, specialties and availability.");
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
        searchField.setPreferredSize(new Dimension(200, 38));
        searchField.setToolTipText("Search by doctor ID, name, specialty or contact");
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { scheduleSearch(); }
            @Override public void removeUpdate(DocumentEvent e) { scheduleSearch(); }
            @Override public void changedUpdate(DocumentEvent e) { scheduleSearch(); }
        });
        specializationFilter.setPreferredSize(new Dimension(165, 38));
        specializationFilter.addActionListener(e -> scheduleSearch());
        actions.add(searchField);
        actions.add(specializationFilter);
        ModernButton add = new ModernButton("Add Doctor", UITheme.BLUE, UITheme.BLUE_DARK, 10);
        add.setIcon(IconFactory.plus(16, Color.WHITE));
        add.addActionListener(e -> editDoctor(null));
        actions.add(add);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel createTableCard() {
        RoundedPanel card = new RoundedPanel(14);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        card.setLayout(new BorderLayout(0, 12));

        JPanel tableHeading = new JPanel(new BorderLayout());
        tableHeading.setOpaque(false);
        JLabel title = new JLabel("Doctor Directory");
        title.setFont(UITheme.FONT_MEDIUM);
        title.setForeground(UITheme.TEXT);
        countLabel.setFont(UITheme.FONT_REGULAR);
        countLabel.setForeground(UITheme.MUTED);
        tableHeading.add(title, BorderLayout.WEST);
        tableHeading.add(countLabel, BorderLayout.EAST);
        card.add(tableHeading, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(actionButton("View Profile", () -> withSelectedDoctor(this::showDetails)));
        if (appointmentService != null) {
            actions.add(actionButton("Appointments",
                    () -> withSelectedDoctor(this::showAssignedAppointments)));
        }
        actions.add(actionButton("Edit", () -> withSelectedDoctor(this::editDoctor)));
        actions.add(actionButton("Toggle Availability",
                () -> withSelectedDoctor(this::toggleAvailability)));
        actions.add(actionButton("Delete", () -> withSelectedDoctor(this::confirmDelete)));
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JButton actionButton(String text, Runnable action) {
        JButton button = ModernButton.secondary(text);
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
        String specialty = specializationFilter.getSelectedIndex() == 0
                ? "" : (String) specializationFilter.getSelectedItem();
        countLabel.setText("Loading...");
        new SwingWorker<List<Doctor>, Void>() {
            @Override protected List<Doctor> doInBackground() throws SQLException {
                return service.search(query, specialty);
            }

            @Override protected void done() {
                loading = false;
                try {
                    doctors = get();
                    tableModel.setRowCount(0);
                    for (Doctor doctor : doctors) {
                        tableModel.addRow(new Object[]{doctor.getId(), doctor.getFullName(),
                                doctor.getSpecialization(), doctor.getDepartment(),
                                doctor.getPhone(), doctor.getConsultationFee(),
                                doctor.isAvailable() ? "Available" : "Unavailable"});
                    }
                    countLabel.setText(doctors.size() + " doctor(s)");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Doctor search was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                } finally {
                    if (reloadRequested) refresh();
                }
            }
        }.execute();
    }

    private void editDoctor(Doctor existing) {
        JTextField name = field(existing == null ? "" : existing.getFullName());
        JTextField gender = field(existing == null ? "" : display(existing.getGender()));
        JTextField specialization = field(existing == null ? "" : existing.getSpecialization());
        JTextField qualification = field(existing == null ? "" : display(existing.getQualification()));
        JTextField experience = field(existing == null ? "0" : Integer.toString(existing.getExperienceYears()));
        JTextField phone = field(existing == null ? "" : display(existing.getPhone()));
        JTextField email = field(existing == null ? "" : display(existing.getEmail()));
        JTextField fee = field(existing == null ? "0.00" : existing.getConsultationFee().toPlainString());
        JCheckBox available = new JCheckBox("Available for appointments",
                existing == null || existing.isAvailable());
        JTextField department = field(existing == null ? "" : display(existing.getDepartment()));
        List<JComponent> fields = List.of(name, gender, specialization, qualification, experience,
                phone, email, fee, available, department);
        String[] labels = {"Full name", "Gender", "Specialization", "Qualification",
                "Experience (years)", "Phone", "Email", "Consultation fee", "Availability", "Department"};
        JPanel form = new JPanel(new GridBagLayout());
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
                existing == null ? "Register Doctor" : "Edit Doctor",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        Doctor submitted;
        try {
            int years = Integer.parseInt(experience.getText().trim());
            BigDecimal consultationFee = new BigDecimal(fee.getText().trim());
            submitted = new Doctor(existing == null ? 0 : existing.getId(), name.getText(),
                    gender.getText(), specialization.getText(), qualification.getText(), years,
                    phone.getText(), email.getText(), consultationFee, available.isSelected(),
                    department.getText(), existing == null ? LocalDateTime.now() : existing.getCreatedAt());
        } catch (NumberFormatException e) {
            showError("Experience must be a whole number and consultation fee must be a decimal amount.");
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
                    showError("Doctor save was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private JTextField field(String text) {
        JTextField field = new ModernTextField(text, 24);
        return field;
    }

    private void toggleAvailability(Doctor doctor) {
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws SQLException {
                return service.setAvailability(doctor.getId(), !doctor.isAvailable());
            }

            @Override protected void done() {
                try {
                    if (!get()) showError("The doctor no longer exists.");
                    refresh();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Availability update was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void confirmDelete(Doctor doctor) {
        int choice = JOptionPane.showConfirmDialog(null,
                "Delete doctor " + doctor.getFullName() + "?",
                "Confirm Doctor Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws SQLException {
                return service.delete(doctor.getId());
            }

            @Override protected void done() {
                try {
                    if (!get()) showError("The doctor no longer exists.");
                    refresh();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Doctor deletion was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void showDetails(Doctor doctor) {
        String details = "Doctor ID: " + doctor.getId()
                + "\nName: " + doctor.getFullName()
                + "\nSpecialization: " + doctor.getSpecialization()
                + "\nQualification: " + display(doctor.getQualification())
                + "\nExperience: " + doctor.getExperienceYears() + " years"
                + "\nPhone: " + display(doctor.getPhone())
                + "\nEmail: " + display(doctor.getEmail())
                + "\nConsultation fee: " + doctor.getConsultationFee()
                + "\nAvailability: " + (doctor.isAvailable() ? "Available" : "Unavailable")
                + "\nDepartment: " + display(doctor.getDepartment());
        JOptionPane.showMessageDialog(null, details, "Doctor Profile", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showAssignedAppointments(Doctor doctor) {
        new SwingWorker<List<AppointmentSummary>, Void>() {
            @Override protected List<AppointmentSummary> doInBackground() throws SQLException {
                return appointmentService.search(Long.toString(doctor.getId()), null).stream()
                        .filter(summary -> summary.getAppointment().getDoctorId() == doctor.getId())
                        .toList();
            }

            @Override protected void done() {
                try {
                    List<AppointmentSummary> assigned = get();
                    StringBuilder text = new StringBuilder("Appointments for ")
                            .append(doctor.getFullName()).append("\n\n");
                    if (assigned.isEmpty()) text.append("No appointments found.");
                    for (AppointmentSummary summary : assigned) {
                        text.append(summary.getAppointment().getDate()).append(" · ")
                                .append(summary.getAppointment().getTime()).append(" · ")
                                .append(summary.getPatientName()).append(" · ")
                                .append(summary.getAppointment().getStatus().getLabel()).append('\n');
                    }
                    JOptionPane.showMessageDialog(null, text.toString(),
                            "Doctor Appointments", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Doctor appointment search was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void withSelectedDoctor(java.util.function.Consumer<Doctor> action) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            showError("Select a doctor first.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        long id = ((Number) tableModel.getValueAt(modelRow, 0)).longValue();
        doctors.stream().filter(doctor -> doctor.getId() == id).findFirst().ifPresent(action);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(null, message, "Doctor Management", JOptionPane.ERROR_MESSAGE);
    }

    private String messageFor(Throwable cause) {
        if (cause instanceof IllegalArgumentException) return cause.getMessage();
        if (cause instanceof SQLException sql && sql.getSQLState() != null
                && sql.getSQLState().startsWith("23")) {
            return "This doctor is referenced by other records and cannot be deleted.";
        }
        return "Doctor operation failed: " + cause.getMessage();
    }

    private String display(String value) { return value == null ? "" : value; }
}
