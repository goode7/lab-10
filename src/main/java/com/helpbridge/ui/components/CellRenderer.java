package com.helpbridge.ui.components;

import com.helpbridge.model.Badge;
import com.helpbridge.ui.Ui;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Formats dates, money and booleans, and draws status/priority values as coloured pills. */
public class CellRenderer extends DefaultTableCellRenderer {

    private Color pillColor;

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                   boolean focus, int row, int column) {
        pillColor = null;
        Object shown = value;
        if (value == null) {
            shown = "—";
        } else if (value instanceof LocalDateTime t) {
            shown = Ui.format(t);
        } else if (value instanceof LocalDate d) {
            shown = d.toString();
        } else if (value instanceof BigDecimal b) {
            shown = Ui.money(b);
        } else if (value instanceof Boolean b) {
            shown = b ? "Yes" : "No";
        } else if (value instanceof Badge badge) {
            shown = badge.label();
            pillColor = badge.color();
        }
        JLabel label = (JLabel) super.getTableCellRendererComponent(table, shown, selected, focus, row, column);
        label.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 8, 0, 8));
        label.setHorizontalAlignment(value instanceof Number || value instanceof BigDecimal
                ? SwingConstants.RIGHT : SwingConstants.LEFT);
        if (pillColor != null) {
            label.setFont(label.getFont().deriveFont(Font.BOLD, 11.5f));
            label.setForeground(selected ? Color.WHITE : pillColor);
            label.setHorizontalAlignment(SwingConstants.CENTER);
        } else if (!selected) {
            label.setForeground(Ui.TEXT);
        }
        if (!selected) {
            label.setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC));
        }
        return label;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (pillColor != null) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int textWidth = getFontMetrics(getFont()).stringWidth(getText());
            int w = Math.min(getWidth() - 8, textWidth + 22);
            int h = Math.min(getHeight() - 8, 22);
            int x = (getWidth() - w) / 2;
            int y = (getHeight() - h) / 2;
            Color base = pillColor;
            g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 34));
            g2.fillRoundRect(x, y, w, h, h, h);
            g2.dispose();
            setOpaque(false);
            super.paintComponent(g);
            setOpaque(true);
        } else {
            super.paintComponent(g);
        }
    }
}
