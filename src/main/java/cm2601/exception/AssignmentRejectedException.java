package cm2601.exception;

/**
 * The assignment or status change is not allowed.
 * Covers duplicate assignment, a completed incident, no spare capacity,
 * an incompatible animal category, missing skills, and illegal status changes.
 */
public class AssignmentRejectedException extends RescueSystemException {

    public AssignmentRejectedException(String message) {
        super(message);
    }
}
