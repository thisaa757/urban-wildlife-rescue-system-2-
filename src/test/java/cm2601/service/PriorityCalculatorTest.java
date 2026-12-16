package cm2601.service;

import cm2601.exception.InvalidPriorityDataException;
import cm2601.model.AnimalCondition;
import cm2601.model.EnvironmentalRisk;
import cm2601.model.PriorityAssessment;
import cm2601.model.PriorityLevel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PriorityCalculatorTest {

    private final PriorityCalculator calculator = new PriorityCalculator();

    @Test
    void scoreLandsOnTheDocumentedBandBoundaries() throws Exception {
        assertScore(AnimalCondition.INJURED, true, 1, EnvironmentalRisk.LOW, 80, PriorityLevel.CRITICAL);
        assertScore(AnimalCondition.TRAPPED, true, 1, EnvironmentalRisk.LOW, 75, PriorityLevel.HIGH);
        assertScore(AnimalCondition.INJURED, false, 2, EnvironmentalRisk.MEDIUM, 55, PriorityLevel.HIGH);
        assertScore(AnimalCondition.INJURED, false, 1, EnvironmentalRisk.MEDIUM, 50, PriorityLevel.MEDIUM);
        assertScore(AnimalCondition.ABANDONED, false, 1, EnvironmentalRisk.MEDIUM, 30, PriorityLevel.MEDIUM);
        assertScore(AnimalCondition.ABANDONED, false, 2, EnvironmentalRisk.LOW, 25, PriorityLevel.LOW);
        assertScore(AnimalCondition.INJURED, true, 2, EnvironmentalRisk.HIGH, 110, PriorityLevel.CRITICAL);
    }

    @Test
    void animalCountPointsStopRisingAfterFiveAnimals() throws Exception {
        int five = calculator.assess(AnimalCondition.INJURED, false, 5, EnvironmentalRisk.LOW).getScore();
        int six = calculator.assess(AnimalCondition.INJURED, false, 6, EnvironmentalRisk.LOW).getScore();
        assertEquals(60, five);
        assertEquals(five, six);
    }

    @Test
    void missingPriorityInputsAreRejected() {
        assertThrows(InvalidPriorityDataException.class,
                () -> calculator.assess(null, true, 1, EnvironmentalRisk.LOW));
        assertThrows(InvalidPriorityDataException.class,
                () -> calculator.assess(AnimalCondition.INJURED, true, 0, EnvironmentalRisk.LOW));
        assertThrows(InvalidPriorityDataException.class,
                () -> calculator.assess(AnimalCondition.INJURED, true, 1, null));
    }

    private void assertScore(
            AnimalCondition condition,
            boolean danger,
            int count,
            EnvironmentalRisk risk,
            int score,
            PriorityLevel level
    ) throws Exception {
        PriorityAssessment assessment = calculator.assess(condition, danger, count, risk);
        assertEquals(score, assessment.getScore());
        assertEquals(level, assessment.getLevel());
    }
}
