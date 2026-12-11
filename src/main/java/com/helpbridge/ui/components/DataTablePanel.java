package com.helpbridge.ui.components;

import com.helpbridge.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Reusable list screen: title, search box, optional filter, a sortable table and
 * action buttons that are enabled only when they make sense for the selected row.
 */
public class DataTablePanel<T> extends JPanel implements Refreshable {

    private record SelectionAction<T>(JButton button, Predicate<T> enabledWhen) {
    }

    private final Supplier<List<T>> loader;
    private final ListTableModel<T> model;
    private final JTable table;
    private final TableRowSorter<ListTableModel<T>> sorter;
    private final JTextField search = new JTextField(16);
    private final JComboBox<String> filter = new JComboBox<>();
    private final JLabel countLabel = Ui.subtitle(" ");
    private final JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JPanel north = new JPanel(new BorderLayout(0, 10));
    private final List<SelectionAction<T>> selectionActions = new ArrayList<>();
    private final List<Column<T>> columns;
    private Function<T, String> filterKey;
    private String filterAllLabel = "All";
    private Runnable afterRefresh = () -> { };
    private boolean updatingFilter;

    public DataTablePanel(String title, String subtitle, Supplier<List<T>> loader, List<Column<T>> columns) {
        super(new BorderLayout(0, 12));
        this.loader = loader;
        this.columns = columns;
        setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        model = new ListTableModel<>(columns);
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setDefaultRenderer(Object.class, new CellRenderer());
        table.setAutoCreateRowSorter(false);
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setFont(Ui.font(Font.BOLD, 12f));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 32));

        sorter = new TableRowSorter<>(model);
        Comparator<Object> natural = DataTablePanel::compareValues;
        for (int i = 0; i < columns.size(); i++) {
            sorter.setComparator(i, natural);
            table.getColumnModel().getColumn(i).setPreferredWidth(columns.get(i).width());
        }
        table.setRowSorter(sorter);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtons();
            }
        });

        // ---- header: title + search
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(Ui.title(title));
        titles.add(Box.createVerticalStrut(2));
        titles.add(Ui.subtitle(subtitle));

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tools.setOpaque(false);
        filter.setVisible(false);
        filter.addActionListener(e -> {
            if (!updatingFilter) {
                applyFilter();
            }
        });
        search.putClientProperty("JTextField.placeholderText", "Search...");
        search.setToolTipText("Search all columns");
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        JButton refresh = Ui.secondary("Refresh");
        refresh.addActionListener(e -> refresh());
        tools.add(filter);
        tools.add(new JLabel("Search:"));
        tools.add(search);
        tools.add(refresh);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(titles, BorderLayout.WEST);
        top.add(tools, BorderLayout.EAST);
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        add(north, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(Ui.BORDER));
        add(sp, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        buttonBar.setOpaque(false);
        south.add(buttonBar, BorderLayout.WEST);
        south.add(countLabel, BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);
    }

    /** Adds a drop-down that filters rows by a value such as the status. */
    public DataTablePanel<T> withFilter(String allLabel, Function<T, String> key) {
        this.filterAllLabel = allLabel;
        this.filterKey = key;
        filter.setVisible(true);
        return this;
    }

    /** Puts a component (for example a row of KPI cards) between the title and the table. */
    public DataTablePanel<T> withSummary(JComponent summary) {
        north.add(summary, BorderLayout.CENTER);
        return this;
    }

    /** A button that does not need a selected row (for example "New request"). */
    public JButton addAction(String text, Ui.Style style, Runnable action) {
        JButton b = Ui.button(text, style);
        b.addActionListener(e -> action.run());
        buttonBar.add(b);
        return b;
    }

    /** A button that works on the selected row and is enabled only when {@code enabledWhen} is true. */
    public JButton addSelectionAction(String text, Ui.Style style, Predicate<T> enabledWhen, Consumer<T> action) {
        JButton b = Ui.button(text, style);
        b.addActionListener(e -> selected().ifPresent(action));
        selectionActions.add(new SelectionAction<>(b, enabledWhen));
        buttonBar.add(b);
        updateButtons();
        return b;
    }

    public void onDoubleClick(Consumer<T> action) {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    selected().ifPresent(action);
                }
            }
        });
    }

    public void setAfterRefresh(Runnable afterRefresh) {
        this.afterRefresh = afterRefresh;
    }

    public Optional<T> selected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return Optional.empty();
        }
        return Optional.of(model.rowAt(table.convertRowIndexToModel(viewRow)));
    }

    public List<T> rows() {
        return model.rows();
    }

    public JTable table() {
        return table;
    }

    @Override
    public void refresh() {
        Ui.attempt(this, () -> {
            List<T> data = loader.get();
            model.setRows(data);
            rebuildFilterOptions(data);
            applyFilter();
            afterRefresh.run();
        });
        updateButtons();
    }

    private void rebuildFilterOptions(List<T> data) {
        if (filterKey == null) {
            return;
        }
        Object current = filter.getSelectedItem();
        Set<String> values = new LinkedHashSet<>();
        data.stream().map(filterKey).forEach(values::add);
        updatingFilter = true;
        filter.removeAllItems();
        filter.addItem(filterAllLabel);
        values.stream().sorted().forEach(filter::addItem);
        if (current != null && (values.contains(current.toString()) || filterAllLabel.equals(current))) {
            filter.setSelectedItem(current);
        } else {
            filter.setSelectedIndex(0);
        }
        updatingFilter = false;
    }

    private void applyFilter() {
        String text = search.getText().trim().toLowerCase();
        Object choice = filter.getSelectedItem();
        String wanted = filterKey == null || choice == null || filterAllLabel.equals(choice) ? null : choice.toString();
        sorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends ListTableModel<T>, ? extends Integer> entry) {
                T row = model.rowAt(entry.getIdentifier());
                if (wanted != null && !wanted.equals(filterKey.apply(row))) {
                    return false;
                }
                if (text.isEmpty()) {
                    return true;
                }
                for (Column<T> col : columns) {
                    Object v = col.value().apply(row);
                    if (v != null && v.toString().toLowerCase().contains(text)) {
                        return true;
                    }
                }
                return false;
            }
        });
        int shown = table.getRowCount();
        int total = model.getRowCount();
        countLabel.setText(total == 0 ? "No records yet" : shown == total
                ? total + (total == 1 ? " record" : " records")
                : "Showing " + shown + " of " + total);
        updateButtons();
    }

    private void updateButtons() {
        T row = selected().orElse(null);
        for (SelectionAction<T> a : selectionActions) {
            boolean enabled = false;
            if (row != null) {
                try {
                    enabled = a.enabledWhen().test(row);
                } catch (RuntimeException ignored) {
                    enabled = false;
                }
            }
            a.button().setEnabled(enabled);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int compareValues(Object a, Object b) {
        if (a == null || b == null) {
            return a == null ? (b == null ? 0 : -1) : 1;
        }
        if (a instanceof Comparable ca && a.getClass().equals(b.getClass())) {
            return ca.compareTo(b);
        }
        return a.toString().compareToIgnoreCase(b.toString());
    }
}
