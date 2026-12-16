package cm2601.service;

import java.util.List;

/** Eligible teams in rank order, plus a reason for every team that was excluded. */
public final class MatchResult {

    private final List<TeamMatch> eligible;
    private final List<String> exclusions;

    public MatchResult(List<TeamMatch> eligible, List<String> exclusions) {
        this.eligible = List.copyOf(eligible);
        this.exclusions = List.copyOf(exclusions);
    }

    public List<TeamMatch> getEligible() {
        return eligible;
    }

    public List<String> getExclusions() {
        return exclusions;
    }
}
