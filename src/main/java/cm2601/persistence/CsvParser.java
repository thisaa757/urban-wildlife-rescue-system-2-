package cm2601.persistence;

import cm2601.exception.InvalidCsvException;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads CSV text without using {@code String.split(",")}.
 * Fields may be quoted. A quote inside a quoted field is written as two quotes.
 * Commas and newlines inside quotes are part of the field.
 * Newlines inside fields are stored as {@code \n}. Records may end with {@code \n} or {@code \r\n}.
 * A blank line outside quotes is ignored.
 */
public final class CsvParser {

    private CsvParser() {
    }

    public static List<CsvRecord> parse(String fileName, String text) throws InvalidCsvException {
        if (text == null) {
            throw new InvalidCsvException(List.of(fileName + ": the file was empty."));
        }
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        List<CsvRecord> records = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean fieldStarted = false;
        boolean sawClosingQuote = false;
        int line = 1;
        int recordStartLine = 1;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                        sawClosingQuote = true;
                    }
                } else if (c == '\n') {
                    field.append('\n');
                    line++;
                } else if (c == '\r') {
                    field.append('\n');
                    if (i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                        i++;
                    }
                    line++;
                } else {
                    field.append(c);
                }
                continue;
            }

            if (sawClosingQuote) {
                if (c == ',' || c == '\n' || c == '\r') {
                    sawClosingQuote = false;
                } else {
                    throw new InvalidCsvException(List.of(
                            fileName + " line " + line + ": unexpected character after a closing quote."));
                }
            }

            if (c == '"') {
                if (field.length() > 0) {
                    throw new InvalidCsvException(List.of(
                            fileName + " line " + line + ": a quote was found inside an unquoted field."));
                }
                inQuotes = true;
                fieldStarted = true;
                continue;
            }
            if (c == ',') {
                row.add(field.toString());
                field.setLength(0);
                fieldStarted = false;
                continue;
            }
            if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                if (!fieldStarted && field.length() == 0 && row.isEmpty()) {
                    line++;
                    recordStartLine = line;
                    continue;
                }
                row.add(field.toString());
                records.add(new CsvRecord(recordStartLine, row));
                row = new ArrayList<>();
                field.setLength(0);
                fieldStarted = false;
                line++;
                recordStartLine = line;
                continue;
            }
            field.append(c);
            fieldStarted = true;
        }

        if (inQuotes) {
            throw new InvalidCsvException(List.of(
                    fileName + " line " + recordStartLine + ": a quoted field was not closed."));
        }
        if (fieldStarted || !row.isEmpty()) {
            row.add(field.toString());
            records.add(new CsvRecord(recordStartLine, row));
        }
        return records;
    }
}
