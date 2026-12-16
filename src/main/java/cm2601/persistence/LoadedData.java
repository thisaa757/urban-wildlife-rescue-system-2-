package cm2601.persistence;

import cm2601.model.RescueIncident;
import cm2601.model.RescueTeam;

import java.util.List;

/** Teams and incidents from a successful load, plus any non-fatal warnings. */
public final class LoadedData {

    private final List<RescueTeam> teams;
    private final List<RescueIncident> incidents;
    private final List<String> warnings;
    private final boolean firstRun;

    public LoadedData(List<RescueTeam> teams, List<RescueIncident> incidents, List<String> warnings, boolean firstRun) {
        this.teams = List.copyOf(teams);
        this.incidents = List.copyOf(incidents);
        this.warnings = List.copyOf(warnings);
        this.firstRun = firstRun;
    }

    public List<RescueTeam> getTeams() {
        return teams;
    }

    public List<RescueIncident> getIncidents() {
        return incidents;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public boolean isFirstRun() {
        return firstRun;
    }
}
