package com.aisqlassistant.services;

import com.aisqlassistant.model.QueryHistory;
import com.opencsv.CSVWriter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import javax.swing.table.TableModel;
import java.io.FileWriter;
import java.io.IOException;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Handles all "Export" functionality:
 *  - Query history -> CSV
 *  - Generated/optimized SQL -> .sql file
 *  - Query results (JTable model) -> Excel workbook
 */
public class ExportService {

    public void exportHistoryToCsv(List<QueryHistory> history, Path destination) throws IOException {
        try (CSVWriter writer = new CSVWriter(new FileWriter(destination.toFile()))) {
            writer.writeNext(new String[]{
                    "ID", "Prompt", "Generated SQL", "Optimized SQL", "Explanation",
                    "Action Type", "Execution Time (ms)", "Favorite", "Created At"
            });
            for (QueryHistory h : history) {
                writer.writeNext(new String[]{
                        String.valueOf(h.getId()),
                        nullToEmpty(h.getPrompt()),
                        nullToEmpty(h.getGeneratedSql()),
                        nullToEmpty(h.getOptimizedSql()),
                        nullToEmpty(h.getExplanation()),
                        h.getActionType() != null ? h.getActionType().name() : "",
                        String.valueOf(h.getExecutionTimeMs()),
                        String.valueOf(h.isFavorite()),
                        h.getCreatedAt() != null ? h.getCreatedAt().toString() : ""
                });
            }
        }
    }

    public void exportSqlToFile(String sql, Path destination) throws IOException {
        Files.writeString(destination, sql == null ? "" : sql);
    }

    public void exportResultsToExcel(TableModel model, Path destination) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Query Results");

            Row header = sheet.createRow(0);
            for (int col = 0; col < model.getColumnCount(); col++) {
                header.createCell(col).setCellValue(model.getColumnName(col));
            }

            for (int row = 0; row < model.getRowCount(); row++) {
                Row excelRow = sheet.createRow(row + 1);
                for (int col = 0; col < model.getColumnCount(); col++) {
                    Object value = model.getValueAt(row, col);
                    excelRow.createCell(col).setCellValue(value != null ? value.toString() : "");
                }
            }

            for (int col = 0; col < model.getColumnCount(); col++) {
                sheet.autoSizeColumn(col);
            }

            try (FileOutputStream fos = new FileOutputStream(destination.toFile())) {
                workbook.write(fos);
            }
        }
    }

    private String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
