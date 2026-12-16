package cm2601.model;

import cm2601.exception.InvalidPriorityDataException;

import java.util.Locale;

public enum AnimalCondition {
    INJURED,
    TRAPPED,
    DISPLACED,
    ABANDONED;

    public static AnimalCondition parse(String text) throws InvalidPriorityDataException {
        if (text == null || text.isBlank()) {
            throw new InvalidPriorityDataException(
                    "Animal condition is missing. Use injured, trapped, displaced, or abandoned.");
        }
        String normalised = text.trim().toLowerCase(Locale.ROOT);
        return switch (normalised) {
            case "injured" -> INJURED;
            case "trapped" -> TRAPPED;
            case "displaced" -> DISPLACED;
            case "abandoned" -> ABANDONED;
            default -> throw new InvalidPriorityDataException(
                    "Condition '" + text.trim() + "' is not supported. Use injured, trapped, displaced, or abandoned.");
        };
    }

    public String label() {
        return name().toLowerCase(Locale.ROOT);
    }
}
