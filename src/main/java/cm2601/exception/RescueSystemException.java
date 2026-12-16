package cm2601.exception;

/**
 * Checked base for problems a user or a data file can cause.
 * Callers handle the specific subclass where the brief names that situation.
 */
public class RescueSystemException extends Exception {

    public RescueSystemException(String message) {
        super(message);
    }

    public RescueSystemException(String message, Throwable cause) {
        super(message, cause);
    }
}
