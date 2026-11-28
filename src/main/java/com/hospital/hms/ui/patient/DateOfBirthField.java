package com.hospital.hms.ui.patient;

import com.hospital.hms.ui.IconFactory;
import com.hospital.hms.ui.components.ModernTextField;
import com.hospital.hms.util.DateInput;
import java.awt.BorderLayout;
import java.awt.Component;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;

final class DateOfBirthField extends JPanel {
    private final ModernTextField input;

    DateOfBirthField(LocalDate initialDate) {
        super(new BorderLayout(6, 0));
        setOpaque(false);
        input = new ModernTextField(DateInput.formatDateOfBirth(initialDate), 24);
        input.setToolTipText("Enter date of birth as DD-MM-YYYY; leave blank if unknown.");
        JButton pickerButton = new JButton(IconFactory.calendar(16, com.hospital.hms.ui.theme.UITheme.BLUE));
        pickerButton.setToolTipText("Choose date of birth");
        pickerButton.getAccessibleContext().setAccessibleName("Choose date of birth");
        pickerButton.setFocusable(false);
        pickerButton.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        pickerButton.addActionListener(event -> showDatePicker(pickerButton));
        add(input, BorderLayout.CENTER);
        add(pickerButton, BorderLayout.EAST);
    }

    String getText() {
        return input.getText();
    }

    private void showDatePicker(Component owner) {
        LocalDate initialDate;
        try {
            LocalDate typedDate = DateInput.parseOptionalDateOfBirth(input.getText());
            initialDate = typedDate == null ? LocalDate.now() : typedDate;
        } catch (IllegalArgumentException e) {
            initialDate = LocalDate.now();
        }
        if (initialDate.isAfter(LocalDate.now())) initialDate = LocalDate.now();

        Date maximum = toDate(LocalDate.now());
        JSpinner spinner = new JSpinner(new SpinnerDateModel(
                toDate(initialDate), null, maximum, java.util.Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "dd-MM-yyyy"));
        int choice = JOptionPane.showConfirmDialog(owner, spinner, "Choose date of birth",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice == JOptionPane.OK_OPTION) {
            LocalDate selected = ((Date) spinner.getValue()).toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDate();
            input.setText(DateInput.formatDateOfBirth(selected));
        }
    }

    private static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
