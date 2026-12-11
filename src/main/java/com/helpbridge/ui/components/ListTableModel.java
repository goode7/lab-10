package com.helpbridge.ui.components;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** A read-only table model backed by a list of objects. */
public class ListTableModel<T> extends AbstractTableModel {

    private final List<Column<T>> columns;
    private List<T> rows = new ArrayList<>();

    public ListTableModel(List<Column<T>> columns) {
        this.columns = columns;
    }

    public void setRows(List<T> rows) {
        this.rows = new ArrayList<>(rows);
        fireTableDataChanged();
    }

    public T rowAt(int modelIndex) {
        return rows.get(modelIndex);
    }

    public List<T> rows() {
        return rows;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).name();
    }

    @Override
    public Object getValueAt(int row, int column) {
        return columns.get(column).value().apply(rows.get(row));
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }
}
