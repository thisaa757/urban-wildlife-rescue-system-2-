package cm2601.service;

import cm2601.exception.InvalidPriorityDataException;
import cm2601.model.AnimalCondition;
import cm2601.model.EnvironmentalRisk;
import cm2601.model.PriorityAssessment;
import cm2601.model.PriorityLevel;

/**
 * Turns condition, immediate danger, animal count, and environmental risk into a score.
 *
 * <p>These weights are design assumptions. The brief does not give a formula.
 * They are named here so the banding can be explained with the same numbers every time.
 *
 * <pre>
 * Condition: injured 30, trapped 25, displaced 15, abandoned 10
 * Immediate danger: yes 40, no 0
 * Animals: 5 points each, capped at 25 (the 6th animal does not add more)
 * Environmental risk: low 5, medium 15, high 30
 *
 * Critical: 80 and above
 * High:     55 to 79
 * Medium:   30 to 54
 * Low:      29 and below
 *
 * Examples:
 * injured + danger + 2 animals + high risk = 30+40+10+30 = 110 Critical
 * trapped + danger + 1 animal + low risk   = 25+40+5+5   = 75  High
 * injured + no danger + 1 + medium         = 30+0+5+15   = 50  Medium
 * abandoned + no danger + 1 + low          = 10+0+5+5    = 20  Low
 * Every part is a multiple of 5, so scores land on multiples of 5.
 * 80 is Critical and 75 is High. 55 is High and 50 is Medium. 30 is Medium and 25 is Low.
 * </pre>
 */
public class PriorityCalculator {

    public static final int CONDITION_INJURED = 30;
    public static final int CONDITION_TRAPPED = 25;
    public static final int CONDITION_DISPLACED = 15;
    public static final int CONDITION_ABANDONED = 10;
    public static final int IMMEDIATE_DANGER_YES = 40;
    public static final int IMMEDIATE_DANGER_NO = 0;
    public static final int POINTS_PER_ANIMAL = 5;
    public static final int ANIMAL_COUNT_POINTS_CAP = 25;
    public static final int RISK_LOW = 5;
    public static final int RISK_MEDIUM = 15;
    public static final int RISK_HIGH = 30;
    public static final int CRITICAL_AT_LEAST = 80;
    public static final int HIGH_AT_LEAST = 55;
    public static final int MEDIUM_AT_LEAST = 30;

    public PriorityAssessment assess(
            AnimalCondition condition,
            boolean immediateDanger,
            int animalCount,
            EnvironmentalRisk risk
    ) throws InvalidPriorityDataException {
        if (condition == null) {
            throw new InvalidPriorityDataException("Animal condition is required before a priority can be calculated.");
        }
        if (risk == null) {
            throw new InvalidPriorityDataException("Environmental risk is required before a priority can be calculated.");
        }
        if (animalCount < 1) {
            throw new InvalidPriorityDataException("Number of animals must be at least 1 before a priority can be calculated.");
        }
        int conditionPoints = conditionPoints(condition);
        int dangerPoints = immediateDanger ? IMMEDIATE_DANGER_YES : IMMEDIATE_DANGER_NO;
        int countPoints = Math.min(ANIMAL_COUNT_POINTS_CAP, animalCount * POINTS_PER_ANIMAL);
        int riskPoints = riskPoints(risk);
        int score = conditionPoints + dangerPoints + countPoints + riskPoints;
        PriorityLevel level = levelFor(score);
        String explanation = condition.label() + " " + conditionPoints
                + " + danger " + dangerPoints
                + " + animals " + countPoints
                + " (cap " + ANIMAL_COUNT_POINTS_CAP + ")"
                + " + " + risk.label() + " risk " + riskPoints
                + " = " + score + " " + level.label();
        return new PriorityAssessment(score, level, explanation);
    }

    public static PriorityLevel levelFor(int score) {
        if (score >= CRITICAL_AT_LEAST) {
            return PriorityLevel.CRITICAL;
        }
        if (score >= HIGH_AT_LEAST) {
            return PriorityLevel.HIGH;
        }
        if (score >= MEDIUM_AT_LEAST) {
            return PriorityLevel.MEDIUM;
        }
        return PriorityLevel.LOW;
    }

    private static int conditionPoints(AnimalCondition condition) {
        return switch (condition) {
            case INJURED -> CONDITION_INJURED;
            case TRAPPED -> CONDITION_TRAPPED;
            case DISPLACED -> CONDITION_DISPLACED;
            case ABANDONED -> CONDITION_ABANDONED;
        };
    }

    private static int riskPoints(EnvironmentalRisk risk) {
        return switch (risk) {
            case LOW -> RISK_LOW;
            case MEDIUM -> RISK_MEDIUM;
            case HIGH -> RISK_HIGH;
        };
    }
}
