package com.hospital.hms;

import com.hospital.hms.ui.LoginFrame;
import com.hospital.hms.ui.theme.UITheme;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        System.setProperty("sun.java2d.dpiaware", "true");
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // The application supplies its own colors and spacing.
            }
            UITheme.installDefaults();
            new LoginFrame().setVisible(true);
        });
    }
}
