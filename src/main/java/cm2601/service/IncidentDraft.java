package cm2601.service;

import java.time.LocalDateTime;

/** The fields collected from a reporter before an id and a priority score exist. */
public final class IncidentDraft {

    private final String animalText;
    private final String conditionText;
    private final String location;
    private final int animalCount;
    private final boolean immediateDanger;
    private final String riskText;
    private final String specialRequirements;
    private final String reporterName;
    private final String reporterContact;
    private final String reporterRoleText;
    private final LocalDateTime reportedAt;

    public IncidentDraft(
            String animalText,
            String conditionText,
            String location,
            int animalCount,
            boolean immediateDanger,
            String riskText,
            String specialRequirements,
            String reporterName,
            String reporterContact,
            String reporterRoleText,
            LocalDateTime reportedAt
    ) {
        this.animalText = animalText;
        this.conditionText = conditionText;
        this.location = location;
        this.animalCount = animalCount;
        this.immediateDanger = immediateDanger;
        this.riskText = riskText;
        this.specialRequirements = specialRequirements;
        this.reporterName = reporterName;
        this.reporterContact = reporterContact;
        this.reporterRoleText = reporterRoleText;
        this.reportedAt = reportedAt;
    }

    public String getAnimalText() {
        return animalText;
    }

    public String getConditionText() {
        return conditionText;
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

    public String getRiskText() {
        return riskText;
    }

    public String getSpecialRequirements() {
        return specialRequirements;
    }

    public String getReporterName() {
        return reporterName;
    }

    public String getReporterContact() {
        return reporterContact;
    }

    public String getReporterRoleText() {
        return reporterRoleText;
    }

    public LocalDateTime getReportedAt() {
        return reportedAt;
    }
}
