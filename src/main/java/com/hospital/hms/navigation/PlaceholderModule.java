package com.hospital.hms.navigation;

import com.hospital.hms.ui.components.RoundedPanel;
import com.hospital.hms.ui.theme.UITheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public final class PlaceholderModule implements Module {
    private final String id;
    private final String title;
    private final String description;

    public PlaceholderModule(String id, String title, String description) {
        this.id = id;
        this.title = title;
        this.description = description;
    }

    @Override public String id() { return id; }
    @Override public String title() { return title; }

    @Override
    public JPanel createView() {
        RoundedPanel panel = new RoundedPanel(18);
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        panel.setLayout(new GridBagLayout());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.insets = new Insets(0, 0, 16, 0);
        JLabel icon = new JLabel("HMS");
        icon.setOpaque(true);
        icon.setBackground(new Color(232, 239, 255));
        icon.setForeground(UITheme.BLUE);
        icon.setFont(new Font("Segoe UI", Font.BOLD, 18));
        icon.setHorizontalAlignment(SwingConstants.CENTER);
        icon.setPreferredSize(new java.awt.Dimension(72, 72));
        panel.add(icon, c);

        c.gridy = 1;
        c.insets = new Insets(0, 0, 8, 0);
        JLabel heading = new JLabel(title);
        heading.setFont(UITheme.FONT_TITLE);
        heading.setForeground(UITheme.TEXT);
        panel.add(heading, c);

        c.gridy = 2;
        c.insets = new Insets(0, 0, 20, 0);
        JLabel text = new JLabel("<html><body style='width:430px;text-align:center'>" + description
                + "</body></html>");
        text.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        text.setForeground(UITheme.MUTED);
        text.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(text, c);

        c.gridy = 3;
        JLabel status = new JLabel("Integration pending");
        status.setOpaque(true);
        status.setBackground(new Color(255, 245, 224));
        status.setForeground(new Color(174, 115, 20));
        status.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        status.setFont(UITheme.FONT_MEDIUM);
        panel.add(status, c);
        return panel;
    }
}
