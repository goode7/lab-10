package com.helpbridge.ui.components;

import com.helpbridge.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;

/** A page of KPI cards and charts. The work area supplies the code that fills them in. */
public class DashboardPanel extends JPanel implements Refreshable {

    private final JPanel kpis = new JPanel(new GridLayout(1, 0, 12, 0));
    private final JPanel charts = new JPanel(new GridLayout(0, 2, 12, 12));
    private Runnable updater = () -> { };

    public DashboardPanel(String title, String subtitle) {
        super(new BorderLayout());
        setBackground(Ui.BG);
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.add(Ui.title(title));
        head.add(Box.createVerticalStrut(2));
        head.add(Ui.subtitle(subtitle));
        head.setAlignmentX(LEFT_ALIGNMENT);

        kpis.setOpaque(false);
        kpis.setAlignmentX(LEFT_ALIGNMENT);
        charts.setOpaque(false);
        charts.setAlignmentX(LEFT_ALIGNMENT);

        content.add(head);
        content.add(Box.createVerticalStrut(14));
        content.add(kpis);
        content.add(Box.createVerticalStrut(14));
        content.add(charts);

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(content, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(holder);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Ui.BG);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        add(sp, BorderLayout.CENTER);
    }

    public KpiCard kpi(String caption, Color accent) {
        KpiCard card = new KpiCard(caption, accent);
        kpis.add(card);
        return card;
    }

    public BarChart chart(String title) {
        BarChart chart = new BarChart(title);
        charts.add(chart);
        return chart;
    }

    public void onRefresh(Runnable updater) {
        this.updater = updater;
    }

    @Override
    public void refresh() {
        Ui.attempt(this, updater);
        revalidate();
        repaint();
    }
}
