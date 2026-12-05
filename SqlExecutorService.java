package com.aisqlassistant.services;

import com.aisqlassistant.database.DatabaseManager;
import com.aisqlassistant.model.QueryResult;
import com.aisqlassistant.utils.SqlTextUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Executes arbitrary SQL statements against MySQL via JDBC and packages the
 * outcome (rows, affected-row count, timing, or error) into a QueryResult
 * that the GUI can render directly in a JTable.
 */
public class SqlExecutorService {

    private final DatabaseManager dbManager = DatabaseManager.getInstance();

    public QueryResult execute(String sql) {
        if (SqlTextUtil.isBlank(sql)) {
            return QueryResult.forError("Cannot execute an empty query.", 0);
        }

        long start = System.currentTimeMillis();
        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement()) {

            boolean isResultSet = stmt.execute(sql);
            long elapsed = System.currentTimeMillis() - start;

            if (isResultSet) {
                try (ResultSet rs = stmt.getResultSet()) {
                    return buildSelectResult(rs, elapsed);
                }
            } else {
                int affected = stmt.getUpdateCount();
                return QueryResult.forUpdate(affected, elapsed);
            }

        } catch (SQLException e) {
            long elapsed = System.currentTimeMillis() - start;
            return QueryResult.forError(formatSqlError(e), elapsed);
        }
    }

    private QueryResult buildSelectResult(ResultSet rs, long elapsedMs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int columnCount = meta.getColumnCount();

        List<String> columnNames = new ArrayList<>();
        for (int i = 1; i <= columnCount; i++) {
            columnNames.add(meta.getColumnLabel(i));
        }

        List<Object[]> rows = new ArrayList<>();
        while (rs.next()) {
            Object[] row = new Object[columnCount];
            for (int i = 1; i <= columnCount; i++) {
                row[i - 1] = rs.getObject(i);
            }
            rows.add(row);
        }

        return QueryResult.forSelect(columnNames, rows, elapsedMs);
    }

    /** Translates common raw JDBC/MySQL errors into clearer messages for the user and the AI Debugger. */
    private String formatSqlError(SQLException e) {
        String msg = e.getMessage();
        String sqlState = e.getSQLState();

        if (sqlState != null) {
            if (sqlState.startsWith("08")) {
                return "Database connection error: " + msg;
            }
            if ("23000".equals(sqlState)) {
                return "Constraint violation (duplicate entry or foreign key issue): " + msg;
            }
        }
        return msg;
    }
}
