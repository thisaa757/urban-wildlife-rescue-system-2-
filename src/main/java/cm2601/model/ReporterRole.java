package cm2601.model;

import cm2601.exception.InvalidReportException;

import java.util.Locale;

public enum ReporterRole {
    PUBLIC,
    STAFF;

    public static ReporterRole parse(String text) throws InvalidReportException {
        if (text == null || text.isBlank()) {
            throw new InvalidReportException("Reporter role is missing. Use public or staff.");
        }
        String normalised = text.trim().toLowerCase(Locale.ROOT);
        return switch (normalised) {
            case "public", "member of the public", "reporter" -> PUBLIC;
            case "staff", "organisation staff", "organization staff" -> STAFF;
            default -> throw new InvalidReportException(
                    "Reporter role '" + text.trim() + "' is not supported. Use public or staff.");
        };
    }
}
