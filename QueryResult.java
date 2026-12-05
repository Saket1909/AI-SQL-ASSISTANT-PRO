package com.aisqlassistant.model;

import javax.swing.table.DefaultTableModel;
import java.util.List;

/**
 * Holds the outcome of executing a SQL statement: either tabular row data
 * (for SELECT) or an affected-row count (for INSERT/UPDATE/DELETE), plus
 * timing information and any error that occurred.
 */
public class QueryResult {

    private List<String> columnNames;
    private List<Object[]> rows;
    private int affectedRows = -1;
    private long executionTimeMs;
    private String errorMessage;
    private boolean success;

    public static QueryResult forSelect(List<String> columnNames, List<Object[]> rows, long executionTimeMs) {
        QueryResult r = new QueryResult();
        r.columnNames = columnNames;
        r.rows = rows;
        r.executionTimeMs = executionTimeMs;
        r.success = true;
        return r;
    }

    public static QueryResult forUpdate(int affectedRows, long executionTimeMs) {
        QueryResult r = new QueryResult();
        r.affectedRows = affectedRows;
        r.executionTimeMs = executionTimeMs;
        r.success = true;
        return r;
    }

    public static QueryResult forError(String errorMessage, long executionTimeMs) {
        QueryResult r = new QueryResult();
        r.errorMessage = errorMessage;
        r.executionTimeMs = executionTimeMs;
        r.success = false;
        return r;
    }

    public boolean isSuccess() { return success; }
    public String getErrorMessage() { return errorMessage; }
    public long getExecutionTimeMs() { return executionTimeMs; }
    public int getAffectedRows() { return affectedRows; }
    public int getRowCount() { return rows == null ? 0 : rows.size(); }

    /** Converts the result into a Swing table model ready to bind to a JTable. */
    public DefaultTableModel toTableModel() {
        if (rows == null) {
            return new DefaultTableModel(new Object[]{"Result"},
                    0);
        }
        DefaultTableModel model = new DefaultTableModel(columnNames.toArray(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Object[] row : rows) {
            model.addRow(row);
        }
        return model;
    }
}
