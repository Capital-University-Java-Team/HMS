package com.hms.ui.shell;

import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Read-only table model: define columns as (title, getter) pairs, then setRows(...). */
public class ListTableModel<T> extends AbstractTableModel {
    private final List<String> names = new ArrayList<>();
    private final List<Function<T, String>> getters = new ArrayList<>();
    private List<T> rows = new ArrayList<>();

    public ListTableModel<T> column(String name, Function<T, String> getter) {
        names.add(name);
        getters.add(getter);
        return this;
    }

    public void setRows(List<T> newRows) {
        rows = new ArrayList<>(newRows);
        fireTableDataChanged();
    }

    /** The row object currently selected in the table, or null. Handles sorted views. */
    public T selected(JTable table) {
        int r = table.getSelectedRow();
        return r < 0 ? null : rows.get(table.convertRowIndexToModel(r));
    }

    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return names.size(); }
    @Override public String getColumnName(int c) { return names.get(c); }
    @Override public Object getValueAt(int r, int c) { return getters.get(c).apply(rows.get(r)); }
}
