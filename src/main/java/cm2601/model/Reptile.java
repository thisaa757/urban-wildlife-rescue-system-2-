package cm2601.model;

public class Reptile extends Animal {

    public Reptile() {
        super(AnimalCategory.REPTILE);
    }

    @Override
    public String handlingGuidance() {
        return "Use protective gloves, support the body and tail, and avoid sudden movement.";
    }
}
