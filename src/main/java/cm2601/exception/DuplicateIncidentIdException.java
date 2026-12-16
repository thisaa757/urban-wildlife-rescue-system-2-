package cm2601.exception;

/** Two incidents would share one id. */
public class DuplicateIncidentIdException extends RescueSystemException {

    public DuplicateIncidentIdException(String message) {
        super(message);
    }
}
