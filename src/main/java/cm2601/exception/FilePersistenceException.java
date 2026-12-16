package cm2601.exception;

/** A data file could not be read or written. A failed write is never reported as saved. */
public class FilePersistenceException extends RescueSystemException {

    public FilePersistenceException(String message) {
        super(message);
    }

    public FilePersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
