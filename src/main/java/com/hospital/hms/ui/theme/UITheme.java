package com.hospital.hms.ui.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.UIManager;

public final class UITheme {
    public static final Color NAVY = new Color(16, 27, 50);
    public static final Color NAVY_2 = new Color(23, 38, 65);
    public static final Color BLUE = new Color(37, 99, 235);
    public static final Color BLUE_DARK = new Color(29, 78, 216);
    public static final Color BLUE_LIGHT = new Color(239, 246, 255);
    public static final Color CANVAS = new Color(243, 246, 251);
    public static final Color WHITE = Color.WHITE;
    public static final Color TEXT = new Color(23, 32, 51);
    public static final Color MUTED = new Color(100, 116, 139);
    public static final Color BORDER = new Color(226, 232, 240);
    public static final Color SURFACE_ALT = new Color(249, 250, 253);
    public static final Color SELECTION = BLUE_LIGHT;
    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color SUCCESS_LIGHT = new Color(240, 253, 244);
    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color WARNING_LIGHT = new Color(255, 247, 237);
    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color INFO = new Color(2, 132, 199);
    public static final Color PURPLE = new Color(124, 92, 224);

    public static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_MEDIUM = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 24);
    public static final Insets ZERO_INSETS = new Insets(0, 0, 0, 0);

    private UITheme() {}

    public static void installDefaults() {
        UIManager.put("Panel.background", CANVAS);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("TextField.background", WHITE);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", BLUE);
        UIManager.put("TextField.selectionBackground", SELECTION);
        UIManager.put("PasswordField.background", WHITE);
        UIManager.put("PasswordField.foreground", TEXT);
        UIManager.put("PasswordField.caretForeground", BLUE);
        UIManager.put("ComboBox.background", WHITE);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("Button.font", FONT_MEDIUM);
        UIManager.put("Button.background", WHITE);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("Button.focus", BLUE_LIGHT);
        UIManager.put("ComboBox.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(5, 9, 5, 9)));
        UIManager.put("ComboBox.font", FONT_REGULAR);
        UIManager.put("OptionPane.background", CANVAS);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("Table.background", WHITE);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", SELECTION);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("TableHeader.background", SURFACE_ALT);
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("ScrollPane.border", null);
    }
}
