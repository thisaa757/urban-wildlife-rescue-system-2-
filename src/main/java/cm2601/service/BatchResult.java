package cm2601.service;

import cm2601.model.RescueIncident;

/** One concurrent team-search task. Display order is sorted later, not completion order. */
public final class BatchResult {

    private final RescueIncident incident;
    private final MatchResult matches;
    private final String threadName;
    private final String failureMessage;

    private BatchResult(RescueIncident incident, MatchResult matches, String threadName, String failureMessage) {
        this.incident = incident;
        this.matches = matches;
        this.threadName = threadName;
        this.failureMessage = failureMessage;
    }

    public static BatchResult success(RescueIncident incident, MatchResult matches, String threadName) {
        return new BatchResult(incident, matches, threadName, null);
    }

    public static BatchResult failure(RescueIncident incident, String threadName, String failureMessage) {
        return new BatchResult(incident, null, threadName, failureMessage);
    }

    public RescueIncident getIncident() {
        return incident;
    }

    public MatchResult getMatches() {
        return matches;
    }

    public String getThreadName() {
        return threadName;
    }

    public boolean isSuccess() {
        return failureMessage == null;
    }

    public String getFailureMessage() {
        return failureMessage;
    }
}
