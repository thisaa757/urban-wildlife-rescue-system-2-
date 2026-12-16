package cm2601.model;

import cm2601.exception.AssignmentRejectedException;
import cm2601.exception.InvalidAnimalTypeException;
import cm2601.exception.InvalidPriorityDataException;
import cm2601.exception.InvalidReportException;
import cm2601.exception.MissingLocationException;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

/**
 * One reported rescue. Priority inputs do not change after creation.
 * Status and the assigned team change only through the methods below.
 */
public final class RescueIncident {

    private final String id;
    private final LocalDateTime reportedAt;
    private final Animal animal;
    private final AnimalCondition condition;
    private final String location;
    private final int animalCount;
    private final boolean immediateDanger;
    private final EnvironmentalRisk environmentalRisk;
    private final SpecialRequirements specialRequirements;
    private final Reporter reporter;
    private final PriorityAssessment priority;
    private IncidentStatus status;
    private String assignedTeamId;

    private RescueIncident(
            String id,
            LocalDateTime reportedAt,
            Animal animal,
            AnimalCondition condition,
            String location,
            int animalCount,
            boolean immediateDanger,
            EnvironmentalRisk environmentalRisk,
            SpecialRequirements specialRequirements,
            Reporter reporter,
            PriorityAssessment priority,
            IncidentStatus status,
            String assignedTeamId
    ) {
        this.id = id;
        this.reportedAt = reportedAt;
        this.animal = animal;
        this.condition = condition;
        this.location = location;
        this.animalCount = animalCount;
        this.immediateDanger = immediateDanger;
        this.environmentalRisk = environmentalRisk;
        this.specialRequirements = specialRequirements;
        this.reporter = reporter;
        this.priority = priority;
        this.status = status;
        this.assignedTeamId = assignedTeamId;
    }

    public static RescueIncident create(
            String id,
            LocalDateTime reportedAt,
            String animalText,
            String conditionText,
            String location,
            int animalCount,
            boolean immediateDanger,
            String riskText,
            String specialRequirementsText,
            Reporter reporter,
            IncidentStatus status,
            String assignedTeamId,
            PriorityAssessment priority
    ) throws InvalidAnimalTypeException, InvalidPriorityDataException, MissingLocationException, InvalidReportException {
        if (id == null || !id.matches("INC-\\d{4,}")) {
            throw new InvalidReportException("Incident ID must look like INC-0001.");
        }
        if (reportedAt == null) {
            throw new InvalidReportException("Incident " + id + " needs a report time.");
        }
        if (reporter == null) {
            throw new InvalidReportException("Incident " + id + " needs reporter details.");
        }
        if (priority == null) {
            throw new InvalidPriorityDataException("Incident " + id + " has no priority score.");
        }
        if (status == null) {
            throw new InvalidReportException("Incident " + id + " needs a status.");
        }
        Animal animal = Animal.parse(animalText);
        AnimalCondition condition = AnimalCondition.parse(conditionText);
        EnvironmentalRisk risk = EnvironmentalRisk.parse(riskText);
        String cleanLocation = requireLocation(location);
        if (animalCount < 1 || animalCount > 500) {
            throw new InvalidPriorityDataException(
                    "Number of animals must be a whole number from 1 to 500.");
        }
        SpecialRequirements requirements = SpecialRequirements.parse(specialRequirementsText);
        String teamId = assignedTeamId == null ? "" : assignedTeamId.trim();
        if (status == IncidentStatus.PENDING_ASSIGNMENT && !teamId.isEmpty()) {
            throw new InvalidReportException(
                    "Incident " + id + " is pending assignment, so it cannot already name a team.");
        }
        if (status != IncidentStatus.PENDING_ASSIGNMENT && teamId.isEmpty()) {
            throw new InvalidReportException(
                    "Incident " + id + " is " + status.label() + " and must name the assigned team.");
        }
        return new RescueIncident(id, reportedAt, animal, condition, cleanLocation, animalCount,
                immediateDanger, risk, requirements, reporter, priority, status, teamId);
    }

    public static String requireLocation(String location) throws MissingLocationException {
        if (location == null || location.isBlank()) {
            throw new MissingLocationException("Location is required. Enter the approximate place of the animal.");
        }
        String cleaned = location.trim().replace("\r\n", "\n").replace('\r', '\n');
        if (cleaned.length() < 2 || cleaned.length() > 160) {
            throw new MissingLocationException(
                    "Location must be between 2 and 160 characters. '" + location.trim() + "' is not usable.");
        }
        return cleaned;
    }

    public RescueIncident copy() {
        return new RescueIncident(id, reportedAt, animal, condition, location, animalCount, immediateDanger,
                environmentalRisk, specialRequirements, reporter, priority, status, assignedTeamId);
    }

    public void assignTo(String teamId) throws AssignmentRejectedException {
        if (status != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new AssignmentRejectedException(
                    "Incident " + id + " is " + status.label() + " and cannot be assigned again.");
        }
        if (teamId == null || teamId.isBlank()) {
            throw new AssignmentRejectedException("Choose a team before assigning incident " + id + ".");
        }
        this.assignedTeamId = teamId.trim();
        this.status = IncidentStatus.ASSIGNED;
    }

    public void markInProgress() throws AssignmentRejectedException {
        if (status != IncidentStatus.ASSIGNED) {
            throw new AssignmentRejectedException(
                    "Incident " + id + " is " + status.label() + " and can only be started from Assigned.");
        }
        this.status = IncidentStatus.IN_PROGRESS;
    }

    public void complete() throws AssignmentRejectedException {
        if (status != IncidentStatus.ASSIGNED && status != IncidentStatus.IN_PROGRESS) {
            throw new AssignmentRejectedException(
                    "Incident " + id + " is " + status.label() + " and cannot be completed.");
        }
        this.status = IncidentStatus.COMPLETED;
    }

    /** Puts the status back when a save fails, so memory matches the last successful file. */
    public void restoreAfterFailedSave(IncidentStatus previousStatus, String previousTeamId) {
        this.status = previousStatus;
        this.assignedTeamId = previousTeamId;
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getReportedAt() {
        return reportedAt;
    }

    public Animal getAnimal() {
        return animal;
    }

    public AnimalCondition getCondition() {
        return condition;
    }

    public String getLocation() {
        return location;
    }

    public int getAnimalCount() {
        return animalCount;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public EnvironmentalRisk getEnvironmentalRisk() {
        return environmentalRisk;
    }

    public SpecialRequirements getSpecialRequirements() {
        return specialRequirements;
    }

    public Set<Skill> requiredSkills() {
        return specialRequirements.getSkills();
    }

    public Set<Equipment> requiredEquipment() {
        return specialRequirements.getEquipment();
    }

    public Reporter getReporter() {
        return reporter;
    }

    public PriorityAssessment getPriority() {
        return priority;
    }

    public int getPriorityScore() {
        return priority.getScore();
    }

    public PriorityLevel getPriorityLevel() {
        return priority.getLevel();
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public String getAssignedTeamId() {
        return assignedTeamId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RescueIncident incident)) {
            return false;
        }
        return id.equals(incident.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
