package com.sunnyslopes.dungeonfinder.app;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;

public final class ResultTableModel extends AbstractTableModel {
    private final List<ResultRow> rows = new ArrayList<>();
    private boolean multiMode;

    public void setMultiMode(boolean multiMode) {
        this.multiMode = multiMode;
        fireTableStructureChanged();
    }

    public boolean isMultiMode() {
        return multiMode;
    }

    public void clear() {
        rows.clear();
        fireTableDataChanged();
    }

    public void addAll(List<ResultRow> more) {
        if (more == null || more.isEmpty()) {
            return;
        }
        int from = rows.size();
        rows.addAll(more);
        fireTableRowsInserted(from, rows.size() - 1);
    }

    /** Replace all rows in one shot (already sorted by caller). */
    public void setRows(List<ResultRow> next) {
        rows.clear();
        if (next != null && !next.isEmpty()) {
            rows.addAll(next);
        }
        fireTableDataChanged();
    }

    public ResultRow getRow(int index) {
        return rows.get(index);
    }

    public List<ResultRow> getRows() {
        return List.copyOf(rows);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return multiMode ? 7 : 7;
    }

    @Override
    public String getColumnName(int column) {
        if (multiMode) {
            return switch (column) {
                case 0 -> I18n.get("col.seed");
                case 1 -> I18n.get("col.links");
                case 2 -> I18n.get("col.afk");
                case 3 -> I18n.get("col.origin");
                case 4 -> I18n.get("col.spawners");
                case 5 -> I18n.get("col.tp");
                default -> I18n.get("col.note");
            };
        }
        return switch (column) {
            case 0 -> I18n.get("col.seed");
            case 1 -> "X";
            case 2 -> "Y";
            case 3 -> "Z";
            case 4 -> I18n.get("col.mob");
            case 5 -> I18n.get("col.layer");
            default -> I18n.get("col.source");
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        ResultRow r = rows.get(rowIndex);
        if (multiMode) {
            return switch (columnIndex) {
                case 0 -> Long.toString(r.seed);
                case 1 -> Integer.toString(r.links);
                case 2 -> r.x + " " + r.y + " " + r.z;
                case 3 -> String.format("%.1f", r.originDistance);
                case 4 -> r.spawnersSummary;
                case 5 -> r.tpTarget;
                default -> "";
            };
        }
        return switch (columnIndex) {
            case 0 -> Long.toString(r.seed);
            case 1 -> r.x;
            case 2 -> r.y;
            case 3 -> r.z;
            case 4 -> r.mob;
            case 5 -> r.layer;
            default -> r.source;
        };
    }
}