package cm2601.model;

import cm2601.exception.InvalidPriorityDataException;

import java.util.Locale;

/**
 * Design assumption: the brief asks for location/environmental risk but does not define a scale.
 * The reporter or staff member chooses low, medium, or high. It is not guessed from the location text.
 */
public enum EnvironmentalRisk {
    LOW,
    MEDIUM,
    HIGH;

    public static EnvironmentalRisk parse(String text) throws InvalidPriorityDataException {
        if (text == null || text.isBlank()) {
            throw new InvalidPriorityDataException(
                    "Environmental risk is missing. Use low, medium, or high.");
        }
        String normalised = text.trim().toLowerCase(Locale.ROOT);
        return switch (normalised) {
            case "low" -> LOW;
            case "medium" -> MEDIUM;
            case "high" -> HIGH;
            default -> throw new InvalidPriorityDataException(
                    "Environmental risk '" + text.trim() + "' is not supported. Use low, medium, or high.");
        };
    }

    public String label() {
        return name().toLowerCase(Locale.ROOT);
    }
}
