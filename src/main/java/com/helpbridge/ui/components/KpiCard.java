package com.helpbridge.ui.components;

import com.helpbridge.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;

/** A small card showing one number, such as "Open requests: 4". */
public class KpiCard extends JPanel {

    private final JLabel valueLabel = new JLabel("0");
    private final Color accent;

    public KpiCard(String caption, Color accent) {
        super(new BorderLayout(0, 2));
        this.accent = accent;
        setBackground(Ui.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Ui.BORDER),
                BorderFactory.createEmptyBorder(10, 18, 10, 14)));
        valueLabel.setFont(Ui.font(Font.BOLD, 24f));
        valueLabel.setForeground(Ui.TEXT);
        JLabel captionLabel = new JLabel(caption);
        captionLabel.setFont(Ui.font(Font.PLAIN, 12f));
        captionLabel.setForeground(Ui.MUTED);
        add(valueLabel, BorderLayout.CENTER);
        add(captionLabel, BorderLayout.SOUTH);
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }

    public void setValue(long value) {
        valueLabel.setText(String.valueOf(value));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.setColor(accent);
        g.fillRect(0, 0, 5, getHeight());
    }
}
