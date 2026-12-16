package cm2601.exception;

/** The team does not have every equipment item the incident requires. */
public class MissingEquipmentException extends RescueSystemException {

    public MissingEquipmentException(String message) {
        super(message);
    }
}
