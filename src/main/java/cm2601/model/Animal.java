package cm2601.model;

import cm2601.exception.InvalidAnimalTypeException;

/**
 * Abstract animal. Bird, Reptile, and Mammal supply different handling guidance.
 * The report and the incident screen call {@link #handlingGuidance()}, so the subclass
 * that runs is chosen from the reported category.
 */
public abstract class Animal {

    private final AnimalCategory category;

    protected Animal(AnimalCategory category) {
        this.category = category;
    }

    public final AnimalCategory getCategory() {
        return category;
    }

    public abstract String handlingGuidance();

    public static Animal of(AnimalCategory category) {
        return switch (category) {
            case BIRD -> new Bird();
            case REPTILE -> new Reptile();
            case MAMMAL -> new Mammal();
        };
    }

    public static Animal parse(String text) throws InvalidAnimalTypeException {
        return of(AnimalCategory.parse(text));
    }
}
