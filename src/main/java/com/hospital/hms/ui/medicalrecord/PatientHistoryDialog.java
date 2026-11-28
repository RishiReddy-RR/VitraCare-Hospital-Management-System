package com.hospital.hms.ui.medicalrecord;

import com.hospital.hms.model.MedicalRecord;
import com.hospital.hms.ui.components.RoundedPanel;
import com.hospital.hms.ui.theme.UITheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public final class PatientHistoryDialog {
    private PatientHistoryDialog() {}

    public static void show(long patientId, List<MedicalRecord> history) {
        StringBuilder text = new StringBuilder();
        if (history.isEmpty()) {
            text.append("No medical history has been recorded for this patient.");
        } else {
            for (MedicalRecord record : history) {
                text.append(record.getRecordDate()).append("  ·  Record #")
                        .append(record.getId()).append("  ·  Doctor #")
                        .append(record.getDoctorId()).append('\n')
                        .append("Diagnosis: ").append(display(record.getDiagnosis())).append('\n')
                        .append("Symptoms: ").append(display(record.getSymptoms())).append('\n')
                        .append("Treatment: ").append(display(record.getTreatmentDetails())).append('\n')
                        .append("Prescription: ").append(display(record.getPrescription())).append('\n')
                        .append("Follow-up: ").append(display(record.getFollowUpDate()))
                        .append("\n\n");
            }
        }
        JTextArea details = new JTextArea(text.toString(), 18, 54);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        details.setForeground(UITheme.TEXT);
        details.setBackground(UITheme.SURFACE_ALT);
        details.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JScrollPane scroll = new JScrollPane(details);
        scroll.setPreferredSize(new Dimension(620, 360));

        RoundedPanel body = new RoundedPanel(12);
        body.setBackground(Color.WHITE);
        body.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        body.setLayout(new BorderLayout(0, 10));
        JLabel heading = new JLabel("Clinical history · Patient #" + patientId);
        heading.setFont(UITheme.FONT_MEDIUM);
        heading.setForeground(UITheme.TEXT);
        body.add(heading, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);
        JOptionPane.showMessageDialog(null, body, "Patient Medical History",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private static String display(Object value) {
        return value == null || value.toString().isBlank() ? "Not recorded" : value.toString();
    }
}
