package com.hospital.hms.ui.components;

import com.hospital.hms.ui.theme.UITheme;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;

public final class ModernTable extends JTable {
    public ModernTable(TableModel model) {
        super(model);
        setAutoCreateRowSorter(true);
        setFillsViewportHeight(true);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setRowHeight(42);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setIntercellSpacing(new Dimension(0, 1));
        setGridColor(UITheme.BORDER);
        setFont(UITheme.FONT_REGULAR);
        setSelectionBackground(UITheme.SELECTION);
        setSelectionForeground(UITheme.TEXT);
        setBackground(Color.WHITE);
        setForeground(UITheme.TEXT);
        setDefaultRenderer(Object.class, new StripedRenderer());

        JTableHeader header = getTableHeader();
        header.setFont(UITheme.FONT_MEDIUM);
        header.setForeground(UITheme.MUTED);
        header.setBackground(UITheme.SURFACE_ALT);
        header.setPreferredSize(new Dimension(0, 42));
        header.setReorderingAllowed(false);
    }

    private static final class StripedRenderer extends DefaultTableCellRenderer {
        private StripedRenderer() {
            setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 12));
            setFont(UITheme.FONT_REGULAR);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            if (!selected) {
                setBackground(row % 2 == 0 ? Color.WHITE : UITheme.SURFACE_ALT);
                setForeground(UITheme.TEXT);
            }
            return this;
        }
    }
}
