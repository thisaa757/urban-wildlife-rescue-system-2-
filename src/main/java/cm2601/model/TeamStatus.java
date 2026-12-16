package cm2601.model;

/**
 * Derived, not stored as the source of truth.
 * Unavailable is only the manual block. Assigned means one or more active incidents.
 * Available means the team is not blocked and has no active incident.
 */
public enum TeamStatus {
    AVAILABLE,
    ASSIGNED,
    UNAVAILABLE;

    public String label() {
        return switch (this) {
            case AVAILABLE -> "Available";
            case ASSIGNED -> "Assigned";
            case UNAVAILABLE -> "Unavailable";
        };
    }
}
