package cm2601.exception;

/** Condition, danger, animal count, or environmental risk cannot be scored. */
public class InvalidPriorityDataException extends RescueSystemException {

    public InvalidPriorityDataException(String message) {
        super(message);
    }
}
