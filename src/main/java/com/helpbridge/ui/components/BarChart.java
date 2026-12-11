package com.helpbridge.ui.components;

import com.helpbridge.ui.Ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/** A horizontal bar chart drawn with Java 2D. */
public class BarChart extends JComponent {

    private final String title;
    private Map<String, Integer> data = new LinkedHashMap<>();
    private Function<String, Color> colorFor = k -> Ui.ACCENT;

    public BarChart(String title) {
        this.title = title;
        setPreferredSize(new Dimension(420, 240));
        setOpaque(true);
        setBackground(Ui.SURFACE);
    }

    public void setData(Map<String, Integer> data, Function<String, Color> colorFor) {
        this.data = new LinkedHashMap<>(data);
        if (colorFor != null) {
            this.colorFor = colorFor;
        }
        int needed = 64 + Math.max(1, data.size()) * 34;
        setPreferredSize(new Dimension(getPreferredSize().width, Math.max(160, needed)));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(Ui.BORDER);
        g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);

        g2.setColor(Ui.TEXT);
        g2.setFont(Ui.font(Font.BOLD, 14f));
        g2.drawString(title, 16, 28);

        g2.setFont(Ui.font(Font.PLAIN, 12f));
        FontMetrics fm = g2.getFontMetrics();
        if (data.isEmpty()) {
            g2.setColor(Ui.MUTED);
            g2.drawString("No data yet", 16, 60);
            g2.dispose();
            return;
        }
        int labelWidth = data.keySet().stream().mapToInt(fm::stringWidth).max().orElse(60) + 12;
        labelWidth = Math.min(labelWidth, getWidth() / 2);
        int max = data.values().stream().mapToInt(Integer::intValue).max().orElse(1);
        int barArea = getWidth() - labelWidth - 70;
        int y = 48;
        for (Map.Entry<String, Integer> e : data.entrySet()) {
            g2.setColor(Ui.TEXT);
            String label = e.getKey();
            while (fm.stringWidth(label) > labelWidth - 8 && label.length() > 4) {
                label = label.substring(0, label.length() - 2);
            }
            g2.drawString(label, 16, y + 16);
            int w = max == 0 ? 0 : (int) Math.round(barArea * (e.getValue() / (double) max));
            g2.setColor(new Color(0xEEF2F7));
            g2.fillRoundRect(labelWidth + 16, y + 3, barArea, 18, 8, 8);
            g2.setColor(colorFor.apply(e.getKey()));
            g2.fillRoundRect(labelWidth + 16, y + 3, Math.max(w, 6), 18, 8, 8);
            g2.setColor(Ui.TEXT);
            g2.setFont(Ui.font(Font.BOLD, 12f));
            g2.drawString(String.valueOf(e.getValue()), labelWidth + 24 + barArea, y + 16);
            g2.setFont(Ui.font(Font.PLAIN, 12f));
            y += 34;
        }
        g2.dispose();
    }
}
