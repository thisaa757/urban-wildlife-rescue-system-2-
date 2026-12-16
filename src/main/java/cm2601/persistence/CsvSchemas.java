package cm2601.persistence;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Column names and the timestamp format used by both CSV files. */
public final class CsvSchemas {

    public static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    public static final List<String> INCIDENT_HEADERS = List.of(
            "incidentId",
            "reportedAt",
            "animalCategory",
            "condition",
            "location",
            "animalCount",
            "immediateDanger",
            "environmentalRisk",
            "skills",
            "specialRequirements",
            "reporterName",
            "reporterContact",
            "status",
            "assignedTeamId"
    );

    /** Files saved before the skills column. Those rows still include reporterRole. */
    public static final List<String> LEGACY_INCIDENT_HEADERS = List.of(
            "incidentId",
            "reportedAt",
            "animalCategory",
            "condition",
            "location",
            "animalCount",
            "immediateDanger",
            "environmentalRisk",
            "specialRequirements",
            "reporterName",
            "reporterContact",
            "reporterRole",
            "status",
            "assignedTeamId"
    );

    public static final List<String> TEAM_HEADERS = List.of(
            "teamId",
            "members",
            "animalCategories",
            "skills",
            "equipment",
            "maxSimultaneousIncidents",
            "availability",
            "area"
    );

    /** Older files used true/false in this column. A save rewrites them as available or unavailable. */
    public static final List<String> LEGACY_TEAM_HEADERS = List.of(
            "teamId",
            "members",
            "animalCategories",
            "skills",
            "equipment",
            "maxSimultaneousIncidents",
            "manuallyUnavailable",
            "area"
    );

    private CsvSchemas() {
    }

    public static String formatTime(LocalDateTime time) {
        return TIMESTAMP.format(time);
    }

    public static LocalDateTime parseTime(String text) throws DateTimeParseException {
        return LocalDateTime.parse(text, TIMESTAMP);
    }

    /**
     * Collection fields use {@code |} because a comma would clash with CSV
     * and a member name such as "Silva, Amara" must stay in one piece.
     * This split runs only after the CSV parser has already extracted the field.
     */
    public static List<String> splitPipes(String field) {
        List<String> items = new java.util.ArrayList<>();
        if (field == null || field.isBlank()) {
            return items;
        }
        for (String part : field.split("\\|", -1)) {
            items.add(part.trim());
        }
        return items;
    }

    public static String joinPipes(List<String> items) {
        return String.join("|", items);
    }

    public static boolean parseBoolean(String text) {
        return "true".equals(text);
    }

    public static boolean isBoolean(String text) {
        return "true".equals(text) || "false".equals(text);
    }

    /** {@code unavailable} means the team is blocked. {@code available} means it is not. */
    public static boolean unavailableFromAvailability(String text) {
        return "unavailable".equals(text);
    }

    public static boolean isAvailability(String text) {
        return "available".equals(text) || "unavailable".equals(text);
    }

    public static String availabilityLabel(boolean manuallyUnavailable) {
        return manuallyUnavailable ? "unavailable" : "available";
    }
}
