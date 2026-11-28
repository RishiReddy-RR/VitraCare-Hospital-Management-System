package com.hospital.hms.ui.components;

import com.hospital.hms.config.AppConfig;
import com.hospital.hms.ui.theme.UITheme;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JLabel;

public final class DataModeBadge {
    private DataModeBadge() {}

    public static JLabel create() {
        boolean demo = AppConfig.demoMode();
        JLabel badge = new JLabel(demo
                ? "DEMO · in-memory only; not saved"
                : "MYSQL · persistent database records");
        badge.setOpaque(true);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setForeground(demo ? UITheme.WARNING : UITheme.SUCCESS);
        badge.setBackground(demo ? UITheme.WARNING_LIGHT : UITheme.SUCCESS_LIGHT);
        badge.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
        return badge;
    }
}
