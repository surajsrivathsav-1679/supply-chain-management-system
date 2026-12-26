package supply.chain.management.util;

import javax.swing.table.TableModel;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Exports tabular data and reports to CSV files using try-with-resources.
 */
public final class CsvExporter {

    private CsvExporter() {
    }

    public static void exportTableModel(TableModel model, File targetFile) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile, StandardCharsets.UTF_8))) {
            int colCount = model.getColumnCount();
            for (int c = 0; c < colCount; c++) {
                if (c > 0) {
                    writer.write(',');
                }
                writer.write(escapeCsv(model.getColumnName(c)));
            }
            writer.newLine();

            int rowCount = model.getRowCount();
            for (int r = 0; r < rowCount; r++) {
                for (int c = 0; c < colCount; c++) {
                    if (c > 0) {
                        writer.write(',');
                    }
                    Object val = model.getValueAt(r, c);
                    writer.write(escapeCsv(val == null ? "" : val.toString()));
                }
                writer.newLine();
            }
        }
    }

    public static void exportRows(List<String> headers, List<String[]> rows, File targetFile) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile, StandardCharsets.UTF_8))) {
            writer.write(joinCsv(headers.toArray(new String[0])));
            writer.newLine();
            for (String[] row : rows) {
                writer.write(joinCsv(row));
                writer.newLine();
            }
        }
    }

    private static String joinCsv(String[] cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCsv(cells[i]));
        }
        return sb.toString();
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (needsQuotes) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
