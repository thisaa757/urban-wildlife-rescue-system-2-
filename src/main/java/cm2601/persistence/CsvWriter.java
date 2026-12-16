package cm2601.persistence;

import java.util.List;

/**
 * Writes UTF-8 CSV with {@code \n} between records.
 * A field is quoted when it contains a comma, a quote, or a newline.
 * A quote inside a field is doubled.
 */
public final class CsvWriter {

    private CsvWriter() {
    }

    public static String write(List<String> headers, List<List<String>> rows) {
        StringBuilder text = new StringBuilder();
        text.append(formatRow(headers)).append('\n');
        for (List<String> row : rows) {
            text.append(formatRow(row)).append('\n');
        }
        return text.toString();
    }

    static String formatRow(List<String> columns) {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                row.append(',');
            }
            row.append(formatField(columns.get(i)));
        }
        return row.toString();
    }

    static String formatField(String value) {
        String text = value == null ? "" : value;
        boolean quote = text.indexOf(',') >= 0
                || text.indexOf('"') >= 0
                || text.indexOf('\n') >= 0
                || text.indexOf('\r') >= 0;
        if (!quote) {
            return text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
