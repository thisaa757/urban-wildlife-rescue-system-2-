package cm2601.model;

import cm2601.exception.InvalidAnimalTypeException;

import java.util.Locale;

/** The three animal groups this system can record. Fish and other groups are rejected. */
public enum AnimalCategory {
    BIRD,
    REPTILE,
    MAMMAL;

    public static AnimalCategory parse(String text) throws InvalidAnimalTypeException {
        if (text == null || text.isBlank()) {
            throw new InvalidAnimalTypeException("Animal type is missing. Use bird, reptile, or mammal.");
        }
        String normalised = text.trim().toLowerCase(Locale.ROOT);
        return switch (normalised) {
            case "bird", "birds" -> BIRD;
            case "reptile", "reptiles" -> REPTILE;
            case "mammal", "mammals" -> MAMMAL;
            default -> throw new InvalidAnimalTypeException(
                    "Animal type '" + text.trim() + "' is not supported. Use bird, reptile, or mammal.");
        };
    }

    public String label() {
        return name().toLowerCase(Locale.ROOT);
    }
}
