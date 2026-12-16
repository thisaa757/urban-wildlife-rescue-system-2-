package cm2601.exception;

/** The team is manually unavailable, so it cannot take a new incident. */
public class UnavailableTeamException extends RescueSystemException {

    public UnavailableTeamException(String message) {
        super(message);
    }
}
