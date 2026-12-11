package com.helpbridge.ui.workarea;

import com.helpbridge.model.UserAccount;
import com.helpbridge.model.WorkRequest;
import com.helpbridge.service.WorkflowService;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.KpiCard;
import com.helpbridge.ui.components.Refreshable;
import com.helpbridge.ui.dialogs.RequestDetailsDialog;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Base class for the four role screens. Each role gets its own subclass (polymorphism):
 * the main window only knows it is showing "a WorkArea".
 */
public abstract class WorkArea extends JPanel {

    protected final UserAccount user;
    protected final WorkflowService workflow = new WorkflowService();
    private final JTabbedPane tabs = new JTabbedPane();
    private final List<Refreshable> parts = new ArrayList<>();

    protected WorkArea(UserAccount user) {
        super(new BorderLayout());
        this.user = user;
        setBackground(Ui.BG);
        tabs.setFont(Ui.font(Font.BOLD, 13f));
        add(tabs, BorderLayout.CENTER);
        // reload a tab whenever it is opened, so every role always sees the latest data
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() instanceof Refreshable r) {
                r.refresh();
            }
        });
    }

    protected void addTab(String title, JComponent component) {
        tabs.addTab(title, component);
        if (component instanceof Refreshable r) {
            parts.add(r);
        }
    }

    /** Updates a tab title with a counter, e.g. "Parts approvals (2)". */
    protected void setTabCount(JComponent tab, String baseTitle, long count) {
        int index = tabs.indexOfComponent(tab);
        if (index >= 0) {
            tabs.setTitleAt(index, count > 0 ? baseTitle + " (" + count + ")" : baseTitle);
        }
    }

    public void refreshAll() {
        parts.forEach(Refreshable::refresh);
    }

    protected void showDetails(WorkRequest request) {
        Ui.attempt(this, () -> new RequestDetailsDialog(this, request, workflow).setVisible(true));
    }

    /** Runs an action, refreshes every tab, and optionally shows a success message. */
    protected void act(Runnable action, String successMessage) {
        if (Ui.attempt(this, action)) {
            refreshAll();
            if (successMessage != null) {
                Ui.info(this, successMessage);
            }
        }
    }

    /** A row of small KPI cards, used above tables. */
    protected static JPanel summaryRow(KpiCard... cards) {
        JPanel row = new JPanel(new GridLayout(1, cards.length, 12, 0));
        row.setOpaque(false);
        for (KpiCard c : cards) {
            row.add(c);
        }
        return row;
    }

    protected static Color statusColor(String statusLabel) {
        for (var s : com.helpbridge.model.RequestStatus.values()) {
            if (s.label().equals(statusLabel)) {
                return s.color();
            }
        }
        return Ui.ACCENT;
    }

    protected static Color priorityColor(String label) {
        for (var p : com.helpbridge.model.Priority.values()) {
            if (p.label().equals(label)) {
                return p.color();
            }
        }
        return Ui.ACCENT;
    }
}
