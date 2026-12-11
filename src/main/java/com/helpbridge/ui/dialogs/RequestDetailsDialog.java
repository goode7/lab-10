package com.helpbridge.ui.dialogs;

import com.helpbridge.model.HistoryEntry;
import com.helpbridge.model.WorkRequest;
import com.helpbridge.service.WorkflowService;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.CellRenderer;
import com.helpbridge.ui.components.Column;
import com.helpbridge.ui.components.Form;
import com.helpbridge.ui.components.ListTableModel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import java.util.List;

/** Shows everything about one work request, the whole chain it belongs to, and its audit trail. */
public class RequestDetailsDialog extends JDialog {

    public RequestDetailsDialog(Component parent, WorkRequest request, WorkflowService workflow) {
        super(SwingUtilities.getWindowAncestor(parent), "Work request #" + request.getId(), ModalityType.APPLICATION_MODAL);

        List<WorkRequest> chain = workflow.chain(request);
        List<HistoryEntry> history = workflow.historyOf(chain);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Ui.BG);
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        // ---- heading
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.add(Ui.title("#" + request.getId() + "  " + request.getTitle()));
        head.add(Box.createVerticalStrut(3));
        head.add(Ui.subtitle(request.getType().label() + "   ·   " + request.getType().route()
                + (request.getType().isCrossEnterprise() ? "   ·   between enterprises" : "")));
        root.add(head, BorderLayout.NORTH);

        // ---- details: two columns of facts + description
        Form left = new Form();
        left.add("Status", badge(request.getStatus().label(), request.getStatus().color()))
                .add("Priority", badge(request.getPriority().label(), request.getPriority().color()))
                .add("Category", value(request.getCategory().toString()))
                .add("Device", value(request.getAssetTag() == null ? "—" : request.getAssetTag()));
        Form right = new Form();
        right.add("From", value(request.getFromDisplay() + " · " + request.getSenderEnterpriseName()))
                .add("To", value(request.getToDisplay()))
                .add("Created", value(Ui.format(request.getCreatedAt())))
                .add("Updated", value(Ui.format(request.getUpdatedAt())));
        if (request.getResolvedAt() != null) {
            right.add("Resolved", value(Ui.format(request.getResolvedAt())));
        }
        if (request.getEstimatedCost() != null) {
            left.add("Estimated cost", value(Ui.money(request.getEstimatedCost())));
        }
        JPanel facts = new JPanel(new GridLayout(1, 2, 24, 0));
        facts.setOpaque(false);
        facts.add(left.panel());
        facts.add(right.panel());

        JPanel textBlocks = new JPanel();
        textBlocks.setOpaque(false);
        textBlocks.setLayout(new BoxLayout(textBlocks, BoxLayout.Y_AXIS));
        textBlocks.add(textBlock("Description", request.getDescription()));
        if (request.getResolutionNote() != null && !request.getResolutionNote().isBlank()) {
            textBlocks.add(Box.createVerticalStrut(10));
            textBlocks.add(textBlock("Resolution / notes", request.getResolutionNote()));
        }

        JPanel detailCard = new JPanel(new BorderLayout(0, 12));
        detailCard.setBackground(Ui.SURFACE);
        detailCard.setBorder(Ui.cardBorder());
        detailCard.add(facts, BorderLayout.NORTH);
        detailCard.add(textBlocks, BorderLayout.CENTER);

        // ---- chain and history
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Request chain (" + chain.size() + ")", table(chain, List.of(
                new Column<WorkRequest>("ID", w -> w.getId(), 50),
                new Column<WorkRequest>("Type", w -> w.getType().label(), 150),
                new Column<WorkRequest>("Status", WorkRequest::getStatus, 100),
                new Column<WorkRequest>("From", WorkRequest::getFromDisplay, 200),
                new Column<WorkRequest>("To", WorkRequest::getToDisplay, 230),
                new Column<WorkRequest>("Updated", WorkRequest::getUpdatedAt, 140)), request.getId()));
        tabs.addTab("Activity (" + history.size() + ")", table(history, List.of(
                new Column<HistoryEntry>("When", HistoryEntry::createdAt, 140),
                new Column<HistoryEntry>("Request", h -> "#" + h.requestId() + " " + h.requestType().label(), 170),
                new Column<HistoryEntry>("Who", HistoryEntry::userName, 120),
                new Column<HistoryEntry>("Action", HistoryEntry::action, 110),
                new Column<HistoryEntry>("Note", h -> h.note() == null ? "" : h.note(), 360)), -1));

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(detailCard, BorderLayout.NORTH);
        center.add(tabs, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JButton close = Ui.primary("Close");
        close.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttons.setOpaque(false);
        buttons.add(close);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(close);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setSize(960, 720);
        setMinimumSize(new Dimension(760, 560));
        setLocationRelativeTo(getOwner());
    }

    private static JLabel value(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Ui.TEXT);
        return l;
    }

    private static JLabel badge(String text, java.awt.Color color) {
        JLabel l = new JLabel(text);
        l.setFont(Ui.font(Font.BOLD, 12.5f));
        l.setForeground(color);
        return l;
    }

    private static JPanel textBlock(String caption, String text) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(caption);
        l.setFont(Ui.font(Font.BOLD, 12.5f));
        p.add(l, BorderLayout.NORTH);
        JTextArea area = Ui.textArea(3);
        area.setText(text == null ? "" : text);
        area.setEditable(false);
        area.setBackground(new java.awt.Color(0xF8FAFC));
        area.setCaretPosition(0);
        JScrollPane sp = Ui.scroll(area);
        sp.setPreferredSize(new Dimension(600, 70));
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private static <T> JComponent table(List<T> rows, List<Column<T>> columns, int highlightId) {
        ListTableModel<T> model = new ListTableModel<>(columns);
        model.setRows(rows);
        JTable t = new JTable(model);
        t.setDefaultRenderer(Object.class, new CellRenderer());
        t.setRowHeight(30);
        t.setShowVerticalLines(false);
        t.setFillsViewportHeight(true);
        for (int i = 0; i < columns.size(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(columns.get(i).width());
        }
        if (highlightId > 0) {
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i) instanceof WorkRequest w && w.getId() == highlightId) {
                    t.setRowSelectionInterval(i, i);
                }
            }
        }
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createEmptyBorder());
        return sp;
    }
}
