package cm2601.model;

public class Mammal extends Animal {

    public Mammal() {
        super(AnimalCategory.MAMMAL);
    }

    @Override
    public String handlingGuidance() {
        return "Reduce noise, cover the animal if it is stressed, and move it in a secure carrier.";
    }
}
