package cm2601.service;

import cm2601.exception.AssignmentRejectedException;
import cm2601.exception.DuplicateIncidentIdException;
import cm2601.exception.FilePersistenceException;
import cm2601.exception.InvalidAnimalTypeException;
import cm2601.exception.InvalidCsvException;
import cm2601.exception.InvalidPriorityDataException;
import cm2601.exception.InvalidReportException;
import cm2601.exception.InvalidTeamException;
import cm2601.exception.MissingEquipmentException;
import cm2601.exception.MissingLocationException;
import cm2601.exception.RescueSystemException;
import cm2601.exception.UnavailableTeamException;
import cm2601.model.AnimalCondition;
import cm2601.model.EnvironmentalRisk;
import cm2601.model.IncidentStatus;
import cm2601.model.Reporter;
import cm2601.model.ReporterRole;
import cm2601.model.RescueIncident;
import cm2601.model.RescueTeam;
import cm2601.persistence.LoadedData;
import cm2601.persistence.RescueFiles;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The only object the menu uses to change data.
 * One private lock covers reporting, assignment, completion, availability, and saving.
 * Checking that a team is eligible and assigning it happens inside that same lock,
 * so two coordinators cannot give the last spare place to two incidents.
 */
public class RescueCoordinator {

    private static final Logger LOG = Logger.getLogger(RescueCoordinator.class.getName());

    private final Object lock = new Object();
    private final java.nio.file.Path incidentsPath;
    private final java.nio.file.Path teamsPath;
    private final IncidentManager incidents = new IncidentManager();
    private final Map<String, RescueTeam> teams = new LinkedHashMap<>();
    private final PriorityCalculator calculator = new PriorityCalculator();
    private final TeamMatcher matcher = new TeamMatcher();
    private final RescueFiles files = new RescueFiles(calculator);
    private final AtomicInteger batchThreadNumbers = new AtomicInteger();
    private boolean firstRun;
    private List<String> warnings = List.of();

    public RescueCoordinator(java.nio.file.Path dataDirectory) {
        this.incidentsPath = dataDirectory.resolve("incidents.csv");
        this.teamsPath = dataDirectory.resolve("teams.csv");
    }

    public void load() throws InvalidCsvException, FilePersistenceException, DuplicateIncidentIdException {
        synchronized (lock) {
            LoadedData loaded = files.load(incidentsPath, teamsPath);
            teams.clear();
            for (RescueTeam team : loaded.getTeams()) {
                teams.put(team.getTeamId(), team);
            }
            incidents.replaceAll(loaded.getIncidents());
            warnings = loaded.getWarnings();
            firstRun = loaded.isFirstRun();
            LOG.fine(() -> "Loaded " + incidents.all().size() + " incidents and " + teams.size() + " teams.");
        }
    }

    public void save() throws FilePersistenceException {
        synchronized (lock) {
            persist();
        }
    }

    public RescueIncident reportIncident(IncidentDraft draft)
            throws InvalidAnimalTypeException, InvalidPriorityDataException, MissingLocationException,
            InvalidReportException, FilePersistenceException {
        synchronized (lock) {
            AnimalCondition condition = AnimalCondition.parse(draft.getConditionText());
            EnvironmentalRisk risk = EnvironmentalRisk.parse(draft.getRiskText());
            Reporter reporter = Reporter.create(
                    draft.getReporterName(),
                    draft.getReporterContact(),
                    ReporterRole.parse(draft.getReporterRoleText())
            );
            var assessment = calculator.assess(condition, draft.isImmediateDanger(), draft.getAnimalCount(), risk);
            LocalDateTime reportedAt = draft.getReportedAt() == null
                    ? LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
                    : draft.getReportedAt().truncatedTo(ChronoUnit.SECONDS);
            String id = incidents.nextId();
            try {
                RescueIncident incident = RescueIncident.create(
                        id,
                        reportedAt,
                        draft.getAnimalText(),
                        draft.getConditionText(),
                        draft.getLocation(),
                        draft.getAnimalCount(),
                        draft.isImmediateDanger(),
                        draft.getRiskText(),
                        draft.getSpecialRequirements(),
                        reporter,
                        IncidentStatus.PENDING_ASSIGNMENT,
                        "",
                        assessment
                );
                incidents.addIssued(incident);
                try {
                    persist();
                } catch (FilePersistenceException ex) {
                    incidents.remove(id);
                    LOG.log(Level.WARNING, "Incident {0} was not saved. {1}", new Object[]{id, ex.getMessage()});
                    throw ex;
                }
                LOG.fine(() -> "Recorded " + incident.getId() + " as " + incident.getPriorityLevel());
                return incident.copy();
            } catch (InvalidAnimalTypeException | InvalidPriorityDataException | MissingLocationException
                     | InvalidReportException ex) {
                incidents.remove(id);
                throw ex;
            }
        }
    }

    public RescueTeam registerTeam(TeamDraft draft) throws InvalidTeamException, FilePersistenceException {
        synchronized (lock) {
            RescueTeam team = RescueTeam.create(
                    draft.getTeamId(),
                    draft.getMembers(),
                    draft.getAnimalCategories(),
                    draft.getSkills(),
                    draft.getEquipment(),
                    draft.getMaxSimultaneousIncidents(),
                    draft.isManuallyUnavailable(),
                    draft.getArea()
            );
            if (teams.containsKey(team.getTeamId())) {
                throw new InvalidTeamException("Team ID " + team.getTeamId() + " is already registered.");
            }
            teams.put(team.getTeamId(), team);
            try {
                persist();
            } catch (FilePersistenceException ex) {
                teams.remove(team.getTeamId());
                LOG.log(Level.WARNING, "Team {0} was not saved. {1}", new Object[]{team.getTeamId(), ex.getMessage()});
                throw ex;
            }
            return team.copy();
        }
    }

    public MatchResult searchTeams(String incidentId) throws AssignmentRejectedException {
        synchronized (lock) {
            RescueIncident incident = requireIncident(incidentId);
            if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
                throw new AssignmentRejectedException(
                        "Incident " + incident.getId() + " is " + incident.getStatus().label()
                                + ", so it is not waiting for a team.");
            }
            return matcher.match(incident, liveTeams(), workload());
        }
    }

    /**
     * Re-checks category, skills, equipment, manual availability, and spare capacity,
     * then assigns. A team list shown earlier is not trusted.
     */
    public void assignTeam(String incidentId, String teamId)
            throws AssignmentRejectedException, InvalidTeamException, MissingEquipmentException,
            UnavailableTeamException, FilePersistenceException {
        synchronized (lock) {
            RescueIncident incident = requireIncident(incidentId);
            RescueTeam team = requireTeam(teamId);
            if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
                throw new AssignmentRejectedException(
                        "Incident " + incident.getId() + " is " + incident.getStatus().label()
                                + " and cannot be assigned again.");
            }
            Eligibility.throwIfRejected(Eligibility.forNewAssignment(
                    incident, team, incidents.activeAssignments(team.getTeamId())));
            IncidentStatus previousStatus = incident.getStatus();
            String previousTeam = incident.getAssignedTeamId();
            incident.assignTo(team.getTeamId());
            try {
                persistOrRestore(incident, previousStatus, previousTeam);
            } catch (FilePersistenceException ex) {
                LOG.log(Level.WARNING, "Assignment of {0} was not saved.", incident.getId());
                throw ex;
            }
            LOG.fine(() -> "Assigned " + incident.getId() + " to " + team.getTeamId());
        }
    }

    public void markInProgress(String incidentId) throws AssignmentRejectedException, FilePersistenceException {
        synchronized (lock) {
            RescueIncident incident = requireIncident(incidentId);
            IncidentStatus previousStatus = incident.getStatus();
            String previousTeam = incident.getAssignedTeamId();
            incident.markInProgress();
            persistOrRestore(incident, previousStatus, previousTeam);
        }
    }

    public void completeIncident(String incidentId) throws AssignmentRejectedException, FilePersistenceException {
        synchronized (lock) {
            RescueIncident incident = requireIncident(incidentId);
            IncidentStatus previousStatus = incident.getStatus();
            String previousTeam = incident.getAssignedTeamId();
            incident.complete();
            try {
                persistOrRestore(incident, previousStatus, previousTeam);
            } catch (FilePersistenceException ex) {
                LOG.log(Level.WARNING, "Completion of {0} was not saved.", incident.getId());
                throw ex;
            }
            LOG.fine(() -> "Completed " + incident.getId() + ". Capacity for " + previousTeam + " was released once.");
        }
    }

    public void setManuallyUnavailable(String teamId, boolean unavailable)
            throws InvalidTeamException, FilePersistenceException {
        synchronized (lock) {
            RescueTeam team = requireTeam(teamId);
            boolean previous = team.isManuallyUnavailable();
            team.setManuallyUnavailable(unavailable);
            try {
                persist();
            } catch (FilePersistenceException ex) {
                team.setManuallyUnavailable(previous);
                throw ex;
            }
        }
    }

    /**
     * Searches teams for every pending incident on a pool of three threads.
     * The tasks use a snapshot, so they do not assign anyone. Results are returned in the stored priority order.
     */
    public List<BatchResult> processPendingConcurrently() throws RescueSystemException {
        List<RescueIncident> copies;
        List<RescueTeam> teamCopies;
        Map<String, Integer> workload;
        synchronized (lock) {
            copies = copyIncidents(incidents.pendingInPriorityOrder());
            teamCopies = copyTeams();
            workload = Map.copyOf(workload());
        }
        if (copies.isEmpty()) {
            return List.of();
        }
        ExecutorService pool = Executors.newFixedThreadPool(3, batchThreadFactory());
        try {
            List<Future<BatchResult>> futures = new ArrayList<>();
            for (RescueIncident copy : copies) {
                futures.add(pool.submit(() -> searchSnapshot(copy, teamCopies, workload)));
            }
            List<BatchResult> results = new ArrayList<>();
            for (int i = 0; i < futures.size(); i++) {
                try {
                    results.add(futures.get(i).get());
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    results.add(BatchResult.failure(copies.get(i), Thread.currentThread().getName(), cause.getMessage()));
                } catch (InterruptedException ex) {
                    pool.shutdownNow();
                    Thread.currentThread().interrupt();
                    throw new RescueSystemException("Concurrent processing was interrupted.", ex);
                }
            }
            results.sort((left, right) -> IncidentManager.PRIORITY_ORDER.compare(left.getIncident(), right.getIncident()));
            return results;
        } finally {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(30, TimeUnit.SECONDS)) {
                    pool.shutdownNow();
                }
            } catch (InterruptedException ex) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    public String buildReport(LocalDateTime generatedAt) {
        synchronized (lock) {
            return RescueReport.write(incidents.all(), liveTeams(), workload(), generatedAt);
        }
    }

    public void exportReport(java.nio.file.Path path) throws FilePersistenceException {
        String report = buildReport(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        files.writeText(path, report);
    }

    public List<RescueIncident> incidents() {
        synchronized (lock) {
            return copyIncidents(incidents.all());
        }
    }

    public List<RescueIncident> pending() {
        synchronized (lock) {
            return copyIncidents(incidents.pendingInPriorityOrder());
        }
    }

    public List<RescueTeam> teams() {
        synchronized (lock) {
            return copyTeams();
        }
    }

    public int activeAssignments(String teamId) {
        synchronized (lock) {
            return incidents.activeAssignments(teamId);
        }
    }

    public boolean isFirstRun() {
        synchronized (lock) {
            return firstRun;
        }
    }

    public List<String> warnings() {
        synchronized (lock) {
            return warnings;
        }
    }

    private List<RescueIncident> copyIncidents(List<RescueIncident> source) {
        List<RescueIncident> copies = new ArrayList<>();
        for (RescueIncident incident : source) {
            copies.add(incident.copy());
        }
        return copies;
    }

    private List<RescueTeam> copyTeams() {
        List<RescueTeam> copies = new ArrayList<>();
        for (RescueTeam team : teams.values()) {
            copies.add(team.copy());
        }
        return copies;
    }

    private void persistOrRestore(RescueIncident incident, IncidentStatus previousStatus, String previousTeam)
            throws FilePersistenceException {
        try {
            persist();
        } catch (FilePersistenceException ex) {
            incident.restoreAfterFailedSave(previousStatus, previousTeam);
            throw ex;
        }
    }

    private BatchResult searchSnapshot(
            RescueIncident incident,
            List<RescueTeam> teamCopies,
            Map<String, Integer> workload
    ) {
        MatchResult matches = matcher.match(incident, teamCopies, workload);
        return BatchResult.success(incident, matches, Thread.currentThread().getName());
    }

    private ThreadFactory batchThreadFactory() {
        return runnable -> {
            Thread thread = new Thread(runnable, "rescue-batch-" + batchThreadNumbers.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }

    private RescueIncident requireIncident(String incidentId) throws AssignmentRejectedException {
        RescueIncident incident = incidents.find(incidentId);
        if (incident == null) {
            throw new AssignmentRejectedException("No incident with ID " + (incidentId == null ? "" : incidentId.trim()) + ".");
        }
        return incident;
    }

    private RescueTeam requireTeam(String teamId) throws InvalidTeamException {
        if (teamId == null || teamId.isBlank()) {
            throw new InvalidTeamException("Team ID is required.");
        }
        String id = teamId.trim();
        RescueTeam team = teams.get(id);
        if (team == null) {
            for (RescueTeam candidate : teams.values()) {
                if (candidate.getTeamId().equalsIgnoreCase(id)) {
                    team = candidate;
                    break;
                }
            }
        }
        if (team == null) {
            throw new InvalidTeamException("No team with ID " + id + ".");
        }
        return team;
    }

    private List<RescueTeam> liveTeams() {
        return List.copyOf(teams.values());
    }

    private Map<String, Integer> workload() {
        Map<String, Integer> active = new LinkedHashMap<>();
        for (RescueTeam team : teams.values()) {
            active.put(team.getTeamId(), incidents.activeAssignments(team.getTeamId()));
        }
        return active;
    }

    private void persist() throws FilePersistenceException {
        files.save(incidentsPath, teamsPath, incidents.all(), liveTeams());
    }
}
