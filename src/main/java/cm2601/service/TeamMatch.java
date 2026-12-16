package cm2601.service;

import cm2601.model.RescueTeam;

/** One eligible team and the reason it sits where it does in the ranking. */
public final class TeamMatch {

    private final RescueTeam team;
    private final int activeAssignments;
    private final int spareCapacity;
    private final boolean areaPreferred;
    private final String explanation;

    public TeamMatch(RescueTeam team, int activeAssignments, int spareCapacity, boolean areaPreferred, String explanation) {
        this.team = team;
        this.activeAssignments = activeAssignments;
        this.spareCapacity = spareCapacity;
        this.areaPreferred = areaPreferred;
        this.explanation = explanation;
    }

    public RescueTeam getTeam() {
        return team;
    }

    public int getActiveAssignments() {
        return activeAssignments;
    }

    public int getSpareCapacity() {
        return spareCapacity;
    }

    public boolean isAreaPreferred() {
        return areaPreferred;
    }

    public String getExplanation() {
        return explanation;
    }
}
