package com.aisqlassistant.database;

import com.aisqlassistant.model.TableInfo;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reads live schema information (tables, columns, primary/foreign keys)
 * straight from JDBC's DatabaseMetaData, so the Database Explorer and the
 * AI Schema Assistant always reflect the real, current database structure.
 */
public class SchemaDAO {

    private final DatabaseManager dbManager = DatabaseManager.getInstance();

    public List<TableInfo> loadSchema() {
        List<TableInfo> tables = new ArrayList<>();
        try (Connection conn = dbManager.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            String catalog = conn.getCatalog();

            try (ResultSet tableRs = meta.getTables(catalog, null, "%", new String[]{"TABLE"})) {
                while (tableRs.next()) {
                    String tableName = tableRs.getString("TABLE_NAME");
                    tables.add(buildTableInfo(meta, catalog, tableName));
                }
            }
        } catch (SQLException e) {
            System.err.println("Failed to load schema: " + e.getMessage());
        }
        return tables;
    }

    private TableInfo buildTableInfo(DatabaseMetaData meta, String catalog, String tableName) throws SQLException {
        TableInfo info = new TableInfo(tableName);

        Set<String> primaryKeys = new HashSet<>();
        try (ResultSet pkRs = meta.getPrimaryKeys(catalog, null, tableName)) {
            while (pkRs.next()) {
                primaryKeys.add(pkRs.getString("COLUMN_NAME"));
            }
        }

        // column name -> referenced table (for FK columns)
        java.util.Map<String, String> foreignKeys = new java.util.HashMap<>();
        try (ResultSet fkRs = meta.getImportedKeys(catalog, null, tableName)) {
            while (fkRs.next()) {
                foreignKeys.put(fkRs.getString("FKCOLUMN_NAME"), fkRs.getString("PKTABLE_NAME"));
            }
        }

        try (ResultSet colRs = meta.getColumns(catalog, null, tableName, "%")) {
            while (colRs.next()) {
                String colName = colRs.getString("COLUMN_NAME");
                String typeName = colRs.getString("TYPE_NAME");
                int size = colRs.getInt("COLUMN_SIZE");

                TableInfo.ColumnInfo col = new TableInfo.ColumnInfo(colName, typeName + "(" + size + ")");
                col.isPrimaryKey = primaryKeys.contains(colName);
                if (foreignKeys.containsKey(colName)) {
                    col.isForeignKey = true;
                    col.referencesTable = foreignKeys.get(colName);
                }
                info.addColumn(col);
            }
        }

        return info;
    }
}
