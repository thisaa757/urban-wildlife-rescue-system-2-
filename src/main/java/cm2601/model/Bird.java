package cm2601.model;

public class Bird extends Animal {

    public Bird() {
        super(AnimalCategory.BIRD);
    }

    @Override
    public String handlingGuidance() {
        return "Approach quietly, secure the wings, and use a ventilated carrier.";
    }
}
