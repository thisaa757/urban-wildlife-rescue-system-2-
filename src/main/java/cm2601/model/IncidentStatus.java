package cm2601.model;

import cm2601.exception.InvalidReportException;

import java.util.Locale;

/**
 * Pending Assignment -> Assigned -> In Progress -> Completed.
 * Assigned -> Completed is also allowed. In Progress can be skipped.
 */
public enum IncidentStatus {
    PENDING_ASSIGNMENT,
    ASSIGNED,
    IN_PROGRESS,
    COMPLETED;

    public boolean isActive() {
        return this == ASSIGNED || this == IN_PROGRESS;
    }

    public static IncidentStatus parse(String text) throws InvalidReportException {
        if (text == null || text.isBlank()) {
            throw new InvalidReportException("Incident status is missing.");
        }
        String normalised = text.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        try {
            return IncidentStatus.valueOf(normalised);
        } catch (IllegalArgumentException ex) {
            throw new InvalidReportException(
                    "Incident status '" + text.trim() + "' is not supported. "
                            + "Use PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, or COMPLETED.");
        }
    }

    public String label() {
        return switch (this) {
            case PENDING_ASSIGNMENT -> "Pending Assignment";
            case ASSIGNED -> "Assigned";
            case IN_PROGRESS -> "In Progress";
            case COMPLETED -> "Completed";
        };
    }
}
