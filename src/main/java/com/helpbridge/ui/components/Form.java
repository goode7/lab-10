package com.helpbridge.ui.components;

import com.helpbridge.ui.Ui;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Builds a tidy two-column label/field form with GridBagLayout. */
public class Form {

    private final JPanel panel = new JPanel(new GridBagLayout());
    private int row;

    public Form() {
        panel.setOpaque(false);
    }

    public Form add(String label, JComponent field) {
        GridBagConstraints l = new GridBagConstraints();
        l.gridx = 0;
        l.gridy = row;
        l.anchor = field instanceof JScrollPane || field instanceof JTextArea
                ? GridBagConstraints.NORTHWEST : GridBagConstraints.WEST;
        l.insets = new Insets(6, 0, 6, 14);
        JLabel lbl = new JLabel(label);
        lbl.setFont(Ui.font(Font.BOLD, 12.5f));
        lbl.setForeground(Ui.TEXT);
        panel.add(lbl, l);

        GridBagConstraints f = new GridBagConstraints();
        f.gridx = 1;
        f.gridy = row++;
        f.weightx = 1;
        f.fill = GridBagConstraints.HORIZONTAL;
        f.insets = new Insets(6, 0, 6, 0);
        panel.add(field, f);
        return this;
    }

    /** A grey hint line under the previous field. */
    public Form note(String text) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = row++;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 6, 0);
        JLabel l = Ui.subtitle(text);
        panel.add(l, c);
        return this;
    }

    public JPanel panel() {
        return panel;
    }
}
