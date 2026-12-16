package cm2601.exception;

/** An incident was submitted without a usable location. */
public class MissingLocationException extends RescueSystemException {

    public MissingLocationException(String message) {
        super(message);
    }
}
