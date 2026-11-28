package com.hospital.hms.ui.components;

import com.hospital.hms.ui.theme.UITheme;
import java.awt.Graphics;
import java.awt.Insets;

public final class SearchField extends ModernTextField {
    private final String placeholder;

    public SearchField(String placeholder) {
        this.placeholder = placeholder;
        setToolTipText(placeholder);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getText().isEmpty() && !isFocusOwner() && placeholder != null && !placeholder.isBlank()) {
            Insets insets = getInsets();
            graphics.setColor(UITheme.MUTED);
            graphics.setFont(getFont());
            graphics.drawString(placeholder, insets.left + 2,
                    (getHeight() - getFontMetrics(getFont()).getHeight()) / 2
                            + getFontMetrics(getFont()).getAscent());
        }
    }
}
