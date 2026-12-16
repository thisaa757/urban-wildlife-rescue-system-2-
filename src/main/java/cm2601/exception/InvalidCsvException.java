package cm2601.exception;

import java.util.List;

/**
 * The CSV text could not be trusted. The source file is left unchanged.
 * Every discovered row problem is included in the message.
 */
public class InvalidCsvException extends RescueSystemException {

    public InvalidCsvException(List<String> problems) {
        super(format(problems));
    }

    private static String format(List<String> problems) {
        if (problems == null || problems.isEmpty()) {
            return "The CSV file could not be loaded.";
        }
        String noun = problems.size() == 1 ? "problem" : "problems";
        return "The CSV file could not be loaded (" + problems.size() + " " + noun + "):\n- "
                + String.join("\n- ", problems);
    }
}
