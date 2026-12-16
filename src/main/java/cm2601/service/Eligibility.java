package cm2601.service;

import cm2601.exception.AssignmentRejectedException;
import cm2601.exception.MissingEquipmentException;
import cm2601.exception.UnavailableTeamException;
import cm2601.model.Equipment;
import cm2601.model.RescueIncident;
import cm2601.model.RescueTeam;
import cm2601.model.Skill;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * One place for the hard matching rules. Search and assignment both use it,
 * so a team that was suitable a moment ago is checked again at assignment time.
 * Area is not a hard rule. It is only used later to order teams that are already eligible.
 */
public final class Eligibility {

    public enum FailureKind {
        CATEGORY,
        SKILL,
        EQUIPMENT,
        UNAVAILABLE,
        CAPACITY
    }

    public static final class Decision {
        private final FailureKind kind;
        private final String message;

        private Decision(FailureKind kind, String message) {
            this.kind = kind;
            this.message = message;
        }

        public static Decision eligible() {
            return new Decision(null, "");
        }

        public static Decision rejected(FailureKind kind, String message) {
            return new Decision(kind, message);
        }

        public boolean isEligible() {
            return kind == null;
        }

        public FailureKind getKind() {
            return kind;
        }

        public String getMessage() {
            return message;
        }
    }

    private Eligibility() {
    }

    /** Category, skills, and equipment only. Used when checking a rescue that is already saved. */
    public static Decision compatibility(RescueIncident incident, RescueTeam team) {
        if (!team.supports(incident.getAnimal().getCategory())) {
            return Decision.rejected(FailureKind.CATEGORY,
                    team.getTeamId() + " cannot handle " + incident.getAnimal().getCategory().label() + " incidents.");
        }
        List<String> missingSkills = missingNames(
                incident.requiredSkills(), team.getSkills(), Skill::compareNames, Skill::getName);
        if (!missingSkills.isEmpty()) {
            return Decision.rejected(FailureKind.SKILL,
                    team.getTeamId() + " is missing required skill(s): " + String.join(", ", missingSkills) + ".");
        }
        List<String> missingEquipment = missingNames(
                incident.requiredEquipment(), team.getEquipment(), Equipment::compareNames, Equipment::getName);
        if (!missingEquipment.isEmpty()) {
            return Decision.rejected(FailureKind.EQUIPMENT,
                    team.getTeamId() + " is missing required equipment: " + String.join(", ", missingEquipment) + ".");
        }
        return Decision.eligible();
    }

    /** Full rule for a new assignment, including the manual block and spare capacity. */
    public static Decision forNewAssignment(RescueIncident incident, RescueTeam team, int activeAssignments) {
        Decision compatible = compatibility(incident, team);
        if (!compatible.isEligible()) {
            return compatible;
        }
        if (team.isManuallyUnavailable()) {
            return Decision.rejected(FailureKind.UNAVAILABLE,
                    team.getTeamId() + " is manually unavailable, so it cannot take a new incident.");
        }
        if (activeAssignments >= team.getMaxSimultaneousIncidents()) {
            return Decision.rejected(FailureKind.CAPACITY,
                    team.getTeamId() + " is already handling " + activeAssignments + " of "
                            + team.getMaxSimultaneousIncidents() + " incident(s), so it has no spare capacity.");
        }
        return Decision.eligible();
    }

    public static void throwIfRejected(Decision decision)
            throws MissingEquipmentException, UnavailableTeamException, AssignmentRejectedException {
        if (decision.isEligible()) {
            return;
        }
        switch (decision.getKind()) {
            case EQUIPMENT -> throw new MissingEquipmentException(decision.getMessage());
            case UNAVAILABLE -> throw new UnavailableTeamException(decision.getMessage());
            default -> throw new AssignmentRejectedException(decision.getMessage());
        }
    }

    private static <T> List<String> missingNames(
            Set<T> required,
            Set<T> owned,
            Comparator<T> order,
            Function<T, String> name
    ) {
        List<T> missing = new ArrayList<>();
        for (T item : required) {
            if (!owned.contains(item)) {
                missing.add(item);
            }
        }
        missing.sort(order);
        List<String> names = new ArrayList<>();
        for (T item : missing) {
            names.add(name.apply(item));
        }
        return names;
    }
}
