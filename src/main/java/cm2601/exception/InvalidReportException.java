package cm2601.exception;

/** Reporter name, contact, role, or special-requirement text is not usable. */
public class InvalidReportException extends RescueSystemException {

    public InvalidReportException(String message) {
        super(message);
    }
}
