package cm2601.service;

import cm2601.exception.DuplicateIncidentIdException;
import cm2601.model.IncidentStatus;
import cm2601.model.RescueIncident;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores incidents and knows the priority order.
 * It does not assign teams. The coordinator does that while holding its lock.
 */
public class IncidentManager {

    /**
     * Critical before High before Medium before Low.
     * Inside one band: higher score first, then earlier report time, then smaller id.
     */
    public static final Comparator<RescueIncident> PRIORITY_ORDER = Comparator
            .comparingInt((RescueIncident incident) -> incident.getPriorityLevel().rank())
            .thenComparing(Comparator.comparingInt(RescueIncident::getPriorityScore).reversed())
            .thenComparing(RescueIncident::getReportedAt)
            .thenComparing(RescueIncident::getId);

    private final Map<String, RescueIncident> incidents = new LinkedHashMap<>();
    private final IncidentIdGenerator ids = new IncidentIdGenerator();

    /** For incidents read from a file. The id is registered so it will not be issued again. */
    public void addLoaded(RescueIncident incident) throws DuplicateIncidentIdException {
        ids.register(incident.getId());
        incidents.put(incident.getId(), incident);
    }

    /** For an incident whose id was already reserved with {@link #nextId()}. */
    public void addIssued(RescueIncident incident) {
        incidents.put(incident.getId(), incident);
    }

    public void remove(String id) {
        incidents.remove(id);
        ids.release(id);
    }

    public String nextId() {
        return ids.nextId();
    }

    public RescueIncident find(String id) {
        if (id == null) {
            return null;
        }
        return incidents.get(id.trim());
    }

    public List<RescueIncident> all() {
        return List.copyOf(incidents.values());
    }

    public List<RescueIncident> withStatus(IncidentStatus status) {
        return matching(incidents.values(), status);
    }

    static List<RescueIncident> matching(Iterable<RescueIncident> incidents, IncidentStatus status) {
        List<RescueIncident> matches = new ArrayList<>();
        for (RescueIncident incident : incidents) {
            if (incident.getStatus() == status) {
                matches.add(incident);
            }
        }
        if (status == IncidentStatus.PENDING_ASSIGNMENT) {
            matches.sort(PRIORITY_ORDER);
        }
        return matches;
    }

    public List<RescueIncident> pendingInPriorityOrder() {
        return withStatus(IncidentStatus.PENDING_ASSIGNMENT);
    }

    public int activeAssignments(String teamId) {
        int count = 0;
        for (RescueIncident incident : incidents.values()) {
            if (teamId.equals(incident.getAssignedTeamId()) && incident.getStatus().isActive()) {
                count++;
            }
        }
        return count;
    }

    public void clear() {
        incidents.clear();
        ids.clear();
    }

    public void replaceAll(List<RescueIncident> loaded) throws DuplicateIncidentIdException {
        clear();
        for (RescueIncident incident : loaded) {
            addLoaded(incident);
        }
    }
}
