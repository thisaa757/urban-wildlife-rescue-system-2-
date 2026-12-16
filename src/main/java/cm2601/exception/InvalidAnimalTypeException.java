package cm2601.exception;

/** The animal category is missing or not one of bird, reptile, or mammal. */
public class InvalidAnimalTypeException extends RescueSystemException {

    public InvalidAnimalTypeException(String message) {
        super(message);
    }
}
