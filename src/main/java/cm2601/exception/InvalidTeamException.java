package cm2601.exception;

/** Team id, members, categories, skills, equipment, or capacity is not usable. */
public class InvalidTeamException extends RescueSystemException {

    public InvalidTeamException(String message) {
        super(message);
    }
}
