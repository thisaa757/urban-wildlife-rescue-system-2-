package cm2601.persistence;

import java.util.List;

/** One CSV record and the line number where that record starts in the file. */
public final class CsvRecord {

    private final int lineNumber;
    private final List<String> columns;

    public CsvRecord(int lineNumber, List<String> columns) {
        this.lineNumber = lineNumber;
        this.columns = List.copyOf(columns);
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public List<String> getColumns() {
        return columns;
    }

    public String get(int index) {
        return columns.get(index);
    }
}
