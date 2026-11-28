package com.hospital.hms.ui.components;

import com.hospital.hms.ui.theme.UITheme;
import java.awt.Dimension;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.BorderFactory;
import javax.swing.JTextField;

public class ModernTextField extends JTextField {
    public ModernTextField() {
        this(0);
    }

    public ModernTextField(String text, int columns) {
        super(text, columns);
        initializeStyle();
    }

    public ModernTextField(int columns) {
        super(columns);
        initializeStyle();
    }

    private void initializeStyle() {
        setFont(UITheme.FONT_REGULAR);
        setForeground(UITheme.TEXT);
        setCaretColor(UITheme.BLUE);
        setBackground(UITheme.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        setPreferredSize(new Dimension(180, 40));
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(UITheme.BLUE, 1),
                        BorderFactory.createEmptyBorder(9, 12, 9, 12)));
            }

            @Override public void focusLost(FocusEvent e) {
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(UITheme.BORDER),
                        BorderFactory.createEmptyBorder(9, 12, 9, 12)));
            }
        });
    }
}
