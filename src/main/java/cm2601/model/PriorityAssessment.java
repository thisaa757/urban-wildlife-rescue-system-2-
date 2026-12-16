package cm2601.model;

/** The score, the band, and a sentence that shows how the score was built. */
public final class PriorityAssessment {

    private final int score;
    private final PriorityLevel level;
    private final String explanation;

    public PriorityAssessment(int score, PriorityLevel level, String explanation) {
        this.score = score;
        this.level = level;
        this.explanation = explanation;
    }

    public int getScore() {
        return score;
    }

    public PriorityLevel getLevel() {
        return level;
    }

    public String getExplanation() {
        return explanation;
    }
}
