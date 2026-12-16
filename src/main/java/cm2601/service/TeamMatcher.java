package cm2601.service;

import cm2601.model.RescueIncident;
import cm2601.model.RescueTeam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Filters with the hard rules, then ranks the teams that remain.
 *
 * <p>A team is considered only after the incident's animal category. It is added
 * only when it also has every required skill and every special requirement
 * (the equipment named on the incident), and it is available with spare capacity.
 *
 * <p>Ranking assumption: more spare capacity comes first (this is the workload rule).
 * If spare capacity is equal, a team whose area label appears in the location text comes first.
 * That is a text preference only. It is not a distance. If that still ties, the team with fewer
 * active incidents comes first, then the team ID in alphabetical order.
 */
public class TeamMatcher {

    public MatchResult match(RescueIncident incident, List<RescueTeam> teams, Map<String, Integer> activeByTeam) {
        List<TeamMatch> eligible = new ArrayList<>();
        List<String> exclusions = new ArrayList<>();
        for (RescueTeam team : teams) {
            if (!team.supports(incident.getAnimal().getCategory())) {
                exclusions.add(team.getTeamId() + " cannot handle "
                        + incident.getAnimal().getCategory().label() + " incidents.");
                continue;
            }
            int active = activeByTeam.getOrDefault(team.getTeamId(), 0);
            Eligibility.Decision decision = Eligibility.forNewAssignment(incident, team, active);
            if (!decision.isEligible()) {
                exclusions.add(decision.getMessage());
                continue;
            }
            int spare = team.getMaxSimultaneousIncidents() - active;
            boolean areaPreferred = areaMatches(incident.getLocation(), team.getArea());
            eligible.add(new TeamMatch(team, active, spare, areaPreferred,
                    explain(incident, team, active, spare, areaPreferred)));
        }
        eligible.sort(Comparator
                .comparingInt(TeamMatch::getSpareCapacity).reversed()
                .thenComparing(Comparator.comparing(TeamMatch::isAreaPreferred).reversed())
                .thenComparingInt(TeamMatch::getActiveAssignments)
                .thenComparing(match -> match.getTeam().getTeamId()));
        return new MatchResult(eligible, exclusions);
    }

    static boolean areaMatches(String location, String area) {
        if (area == null || area.isBlank() || location == null) {
            return false;
        }
        return location.toLowerCase(Locale.ROOT).contains(area.toLowerCase(Locale.ROOT));
    }

    private static String explain(RescueIncident incident, RescueTeam team, int active, int spare, boolean areaPreferred) {
        String areaText = areaPreferred
                ? " Area label \"" + team.getArea() + "\" appears in the location, so it wins ties on spare capacity."
                : " No area preference.";
        return "Animal category " + incident.getAnimal().getCategory().name()
                + " matches, and the team has the required skills and special requirements. Spare capacity "
                + spare + " of " + team.getMaxSimultaneousIncidents()
                + ". Active incidents: " + active + "." + areaText;
    }
}
