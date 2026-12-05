package com.aisqlassistant.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes one database table for the Database Explorer feature: its
 * columns, primary keys, and foreign keys.
 */
public class TableInfo {

    public static class ColumnInfo {
        public String name;
        public String dataType;
        public boolean isPrimaryKey;
        public boolean isForeignKey;
        public String referencesTable; // populated when isForeignKey is true

        public ColumnInfo(String name, String dataType) {
            this.name = name;
            this.dataType = dataType;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder(name).append(" (").append(dataType).append(")");
            if (isPrimaryKey) sb.append(" [PK]");
            if (isForeignKey) sb.append(" [FK -> ").append(referencesTable).append("]");
            return sb.toString();
        }
    }

    private final String tableName;
    private final List<ColumnInfo> columns = new ArrayList<>();

    public TableInfo(String tableName) {
        this.tableName = tableName;
    }

    public String getTableName() { return tableName; }
    public List<ColumnInfo> getColumns() { return columns; }
    public void addColumn(ColumnInfo column) { columns.add(column); }

    @Override
    public String toString() {
        return tableName;
    }
}
