package cm2601.service;

import cm2601.model.IncidentStatus;
import cm2601.model.RescueIncident;
import cm2601.model.RescueTeam;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** Plain-text report. Assigned and In Progress are separate from pending work. */
public final class RescueReport {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private RescueReport() {
    }

    public static String write(
            List<RescueIncident> incidents,
            List<RescueTeam> teams,
            Map<String, Integer> workload,
            LocalDateTime generatedAt
    ) {
        StringBuilder report = new StringBuilder();
        report.append("Urban Wildlife Rescue Coordination System\n");
        report.append("Rescue report\n");
        report.append("Generated: ").append(generatedAt.format(TIMESTAMP)).append("\n\n");
        report.append("Totals\n");
        report.append("  Teams: ").append(teams.size()).append('\n');
        report.append("  Incidents: ").append(incidents.size()).append('\n');
        for (IncidentStatus status : IncidentStatus.values()) {
            int total = IncidentManager.matching(incidents, status).size();
            report.append("  ").append(status.label()).append(": ").append(total).append('\n');
        }
        report.append('\n');
        appendSection(report, "Completed incidents",
                IncidentManager.matching(incidents, IncidentStatus.COMPLETED));
        appendSection(report, "Incidents pending assignment",
                IncidentManager.matching(incidents, IncidentStatus.PENDING_ASSIGNMENT));
        report.append("Active work is not the same as an unassigned rescue.\n");
        appendSection(report, "Assigned incidents (team chosen, work not started)",
                IncidentManager.matching(incidents, IncidentStatus.ASSIGNED));
        appendSection(report, "In progress incidents",
                IncidentManager.matching(incidents, IncidentStatus.IN_PROGRESS));
        report.append("Team workload\n");
        if (teams.isEmpty()) {
            report.append("  No teams are registered.\n");
        }
        for (RescueTeam team : teams) {
            int active = workload.getOrDefault(team.getTeamId(), 0);
            report.append("  ").append(team.getTeamId())
                    .append(" | ").append(team.derivedStatus(active).label())
                    .append(" | active ").append(active)
                    .append(" of ").append(team.getMaxSimultaneousIncidents())
                    .append('\n');
        }
        return report.toString();
    }

    private static void appendSection(StringBuilder report, String title, List<RescueIncident> incidents) {
        report.append(title).append(" (").append(incidents.size()).append(")\n");
        if (incidents.isEmpty()) {
            report.append("  None.\n\n");
            return;
        }
        for (RescueIncident incident : incidents) {
            report.append("  ").append(incident.getId())
                    .append(" | ").append(incident.getPriorityLevel().label())
                    .append(" | score ").append(incident.getPriorityScore())
                    .append(" | ").append(incident.getAnimal().getCategory().label())
                    .append(" | ").append(incident.getCondition().label())
                    .append(" | ").append(incident.getLocation())
                    .append(" | animals ").append(incident.getAnimalCount())
                    .append(" | danger ").append(incident.isImmediateDanger() ? "yes" : "no")
                    .append('\n');
            report.append("    Reported: ").append(incident.getReportedAt())
                    .append(" by ").append(incident.getReporter().getName())
                    .append(" contact ").append(incident.getReporter().getContact())
                    .append('\n');
            report.append("    Team: ").append(incident.getAssignedTeamId().isEmpty() ? "(not assigned)" : incident.getAssignedTeamId())
                    .append('\n');
            report.append("    Score detail: ").append(incident.getPriority().getExplanation()).append('\n');
            report.append("    Handling: ").append(incident.getAnimal().handlingGuidance()).append('\n');
            report.append("    Skills: ").append(incident.getSpecialRequirements().describeSkills())
                    .append(" | Equipment: ").append(incident.getSpecialRequirements().describeEquipment())
                    .append('\n');
            if (!incident.getSpecialRequirements().getNotes().isEmpty()) {
                report.append("    Notes: ").append(incident.getSpecialRequirements().getNotes()).append('\n');
            }
        }
        report.append('\n');
    }
}
