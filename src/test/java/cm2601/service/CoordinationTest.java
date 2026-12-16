package cm2601.service;

import cm2601.exception.AssignmentRejectedException;
import cm2601.exception.FilePersistenceException;
import cm2601.exception.InvalidAnimalTypeException;
import cm2601.exception.InvalidCsvException;
import cm2601.exception.InvalidTeamException;
import cm2601.exception.MissingEquipmentException;
import cm2601.exception.MissingLocationException;
import cm2601.exception.UnavailableTeamException;
import cm2601.model.Bird;
import cm2601.model.IncidentStatus;
import cm2601.model.Mammal;
import cm2601.model.TeamStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoordinationTest {

    @TempDir
    Path temp;

    @Test
    void pendingIncidentsUseScoreThenTimeThenId() throws Exception {
        RescueCoordinator coordinator = start();
        LocalDateTime morning = LocalDateTime.of(2026, 12, 2, 9, 0);
        LocalDateTime later = morning.plusHours(2);
        coordinator.reportIncident(draft("mammal", "injured", "Central park", 1, true, "high", "", morning));
        coordinator.reportIncident(draft("bird", "injured", "North roof", 2, true, "high", "", later));
        coordinator.reportIncident(draft("bird", "trapped", "South bridge", 1, true, "low", "", later));
        coordinator.reportIncident(draft("bird", "trapped", "North market", 1, true, "low", "", morning));

        List<String> ids = coordinator.pending().stream().map(incident -> incident.getId()).toList();
        assertEquals(List.of("INC-0002", "INC-0001", "INC-0004", "INC-0003"), ids);
    }

    @Test
    void searchExcludesIneligibleTeamsAndRanksSpareCapacityBeforeArea() throws Exception {
        RescueCoordinator coordinator = start();
        coordinator.registerTeam(team("TEAM-NORTH", List.of("bird"), List.of("climbing"), List.of("climbing equipment"), 1, false, "North"));
        coordinator.registerTeam(team("TEAM-WIDE", List.of("bird"), List.of("climbing"), List.of("climbing equipment"), 3, false, "South"));
        coordinator.registerTeam(team("TEAM-MAMMAL", List.of("mammal"), List.of(), List.of(), 2, false, "North"));
        coordinator.registerTeam(team("TEAM-GLOVES", List.of("bird"), List.of("climbing"), List.of("protective gloves"), 2, false, ""));
        coordinator.registerTeam(team("TEAM-OFF", List.of("bird"), List.of("climbing"), List.of("climbing equipment"), 2, true, "North"));
        coordinator.reportIncident(draft("bird", "injured", "North rooftop, 14 King Street", 1, true, "high",
                "skill: climbing, equipment: climbing equipment", LocalDateTime.of(2026, 12, 2, 9, 0)));

        MatchResult result = coordinator.searchTeams("INC-0001");
        assertEquals(List.of("TEAM-WIDE", "TEAM-NORTH"),
                result.getEligible().stream().map(match -> match.getTeam().getTeamId()).toList());
        String exclusions = String.join(" ", result.getExclusions());
        assertTrue(exclusions.contains("TEAM-MAMMAL cannot handle bird"));
        assertTrue(exclusions.contains("TEAM-GLOVES is missing required equipment: climbing equipment"));
        assertTrue(exclusions.contains("TEAM-OFF is manually unavailable"));
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, coordinator.pending().get(0).getStatus());
    }

    @Test
    void assignmentRevalidatesAndDoesNotTrustAnEarlierSearch() throws Exception {
        RescueCoordinator coordinator = readyBirdTeam("TEAM-A", 1, false);
        coordinator.searchTeams("INC-0001");
        coordinator.setManuallyUnavailable("TEAM-A", true);
        assertThrows(UnavailableTeamException.class, () -> coordinator.assignTeam("INC-0001", "TEAM-A"));
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, coordinator.incidents().get(0).getStatus());
    }

    @Test
    void directAssignmentRejectsTheWrongCategoryMissingEquipmentAndASecondJob() throws Exception {
        RescueCoordinator coordinator = start();
        coordinator.registerTeam(team("TEAM-A", List.of("bird"), List.of(), List.of("net"), 1, false, ""));
        coordinator.reportIncident(draft("mammal", "injured", "Central park", 1, false, "low", "", time(1)));
        assertThrows(AssignmentRejectedException.class, () -> coordinator.assignTeam("INC-0001", "TEAM-A"));

        coordinator.reportIncident(draft("bird", "injured", "North roof", 1, false, "low", "equipment: torch", time(2)));
        assertThrows(MissingEquipmentException.class, () -> coordinator.assignTeam("INC-0002", "TEAM-A"));

        coordinator.reportIncident(draft("bird", "trapped", "East path", 1, false, "low", "", time(3)));
        coordinator.reportIncident(draft("bird", "displaced", "South yard", 1, false, "low", "", time(4)));
        coordinator.assignTeam("INC-0003", "TEAM-A");
        assertThrows(AssignmentRejectedException.class, () -> coordinator.assignTeam("INC-0004", "TEAM-A"));
        assertEquals(1, coordinator.activeAssignments("TEAM-A"));
    }

    @Test
    void lifecycleReleasesCapacityOnceAndAllowsASecondJobWhileAssigned() throws Exception {
        RescueCoordinator coordinator = readyBirdTeam("TEAM-A", 2, false);
        coordinator.reportIncident(draft("bird", "injured", "North roof two", 1, false, "low", "", time(2)));
        coordinator.assignTeam("INC-0001", "TEAM-A");
        coordinator.assignTeam("INC-0002", "TEAM-A");
        assertEquals(2, coordinator.activeAssignments("TEAM-A"));
        assertEquals(TeamStatus.ASSIGNED, statusOf(coordinator, "TEAM-A"));

        coordinator.markInProgress("INC-0001");
        coordinator.completeIncident("INC-0001");
        assertEquals(1, coordinator.activeAssignments("TEAM-A"));
        assertThrows(AssignmentRejectedException.class, () -> coordinator.completeIncident("INC-0001"));
        assertEquals(1, coordinator.activeAssignments("TEAM-A"));

        coordinator.completeIncident("INC-0002");
        assertEquals(0, coordinator.activeAssignments("TEAM-A"));
        assertEquals(TeamStatus.AVAILABLE, statusOf(coordinator, "TEAM-A"));
        assertEquals(IncidentStatus.COMPLETED, find(coordinator, "INC-0002").getStatus());
        assertEquals("TEAM-A", find(coordinator, "INC-0002").getAssignedTeamId());
    }

    @Test
    void manualBlockSurvivesCompletion() throws Exception {
        RescueCoordinator coordinator = readyBirdTeam("TEAM-A", 1, false);
        coordinator.assignTeam("INC-0001", "TEAM-A");
        coordinator.setManuallyUnavailable("TEAM-A", true);
        coordinator.completeIncident("INC-0001");
        assertEquals(TeamStatus.UNAVAILABLE, statusOf(coordinator, "TEAM-A"));
        coordinator.reportIncident(draft("bird", "injured", "North roof two", 1, false, "low", "", time(2)));
        assertThrows(UnavailableTeamException.class, () -> coordinator.assignTeam("INC-0002", "TEAM-A"));
    }

    @Test
    void idsStayUniqueAfterLoadAndInvalidInputDoesNotCreateAnIncident() throws Exception {
        RescueCoordinator coordinator = start();
        coordinator.reportIncident(draft("bird", "injured", "North roof", 1, false, "low", "", time(1)));
        RescueCoordinator reloaded = new RescueCoordinator(temp);
        reloaded.load();
        reloaded.reportIncident(draft("mammal", "abandoned", "Central park", 1, false, "low", "", time(2)));
        assertEquals("INC-0002", reloaded.incidents().get(1).getId());

        assertThrows(InvalidAnimalTypeException.class,
                () -> reloaded.reportIncident(draft("fish", "injured", "Dock", 1, false, "low", "", time(3))));
        assertThrows(MissingLocationException.class,
                () -> reloaded.reportIncident(draft("bird", "injured", " ", 1, false, "low", "", time(3))));
        assertEquals(2, reloaded.incidents().size());
    }

    @Test
    void invalidTeamDataIsRejected() throws Exception {
        RescueCoordinator coordinator = start();
        assertThrows(InvalidTeamException.class, () -> coordinator.registerTeam(
                team("TEAM-A", List.of("bird"), List.of(), List.of(), 0, false, "")));
        assertThrows(InvalidTeamException.class, () -> coordinator.registerTeam(
                new TeamDraft("TEAM-A", List.of(), List.of("bird"), List.of(), List.of(), 1, false, "")));
        coordinator.registerTeam(team("TEAM-A", List.of("bird"), List.of(), List.of(), 1, false, ""));
        assertThrows(InvalidTeamException.class, () -> coordinator.registerTeam(
                team("TEAM-A", List.of("bird"), List.of(), List.of(), 1, false, "")));
        assertEquals(1, coordinator.teams().size());
    }

    @Test
    void reportUsesTheAnimalSubclassAndKeepsActiveWorkSeparate() throws Exception {
        RescueCoordinator coordinator = readyBirdTeam("TEAM-A", 1, false);
        coordinator.reportIncident(draft("mammal", "abandoned", "Central park", 1, false, "low", "", time(2)));
        coordinator.assignTeam("INC-0001", "TEAM-A");
        coordinator.completeIncident("INC-0001");

        assertInstanceOf(Bird.class, find(coordinator, "INC-0001").getAnimal());
        assertInstanceOf(Mammal.class, find(coordinator, "INC-0002").getAnimal());
        String report = coordinator.buildReport(LocalDateTime.of(2026, 12, 14, 12, 0));
        assertTrue(report.contains("secure the wings"));
        assertTrue(report.contains("Reduce noise"));
        assertTrue(report.contains("Completed incidents"));
        assertTrue(report.contains("Incidents pending assignment"));
        assertTrue(report.contains("Active work is not the same"));
        int pendingAt = report.indexOf("Incidents pending assignment");
        int completedAt = report.indexOf("Completed incidents");
        assertTrue(completedAt < pendingAt);
        assertTrue(report.substring(pendingAt, report.indexOf("Active work")).contains("INC-0002"));
        assertFalse(report.substring(pendingAt, report.indexOf("Active work")).contains("INC-0001"));
    }

    @Test
    void failedSaveRollsBackTheIncidentAndABadReloadKeepsMemory() throws Exception {
        Path blocked = temp.resolve("not-a-directory");
        Files.writeString(blocked, "blocked");
        RescueCoordinator blockedCoordinator = new RescueCoordinator(blocked);
        blockedCoordinator.load();
        assertThrows(FilePersistenceException.class, () -> blockedCoordinator.reportIncident(
                draft("bird", "injured", "North roof", 1, false, "low", "", time(1))));
        assertEquals(0, blockedCoordinator.incidents().size());

        RescueCoordinator coordinator = start();
        coordinator.reportIncident(draft("bird", "injured", "North roof", 1, false, "low", "", time(1)));
        Path incidents = temp.resolve("incidents.csv");
        byte[] before = Files.readAllBytes(incidents);
        Files.writeString(incidents, "this,is,not,the,header\n");
        assertThrows(InvalidCsvException.class, coordinator::load);
        assertEquals(1, coordinator.incidents().size());
        assertEquals("this,is,not,the,header\n", Files.readString(incidents));
        assertFalse(new String(before).equals(Files.readString(incidents)));
    }

    private RescueCoordinator readyBirdTeam(String teamId, int capacity, boolean unavailable) throws Exception {
        RescueCoordinator coordinator = start();
        coordinator.registerTeam(team(teamId, List.of("bird"), List.of(), List.of(), capacity, unavailable, ""));
        coordinator.reportIncident(draft("bird", "injured", "North roof", 1, false, "low", "", time(1)));
        return coordinator;
    }

    private RescueCoordinator start() throws Exception {
        RescueCoordinator coordinator = new RescueCoordinator(temp);
        coordinator.load();
        assertTrue(coordinator.isFirstRun());
        return coordinator;
    }

    private static TeamStatus statusOf(RescueCoordinator coordinator, String teamId) {
        for (var team : coordinator.teams()) {
            if (team.getTeamId().equals(teamId)) {
                return team.derivedStatus(coordinator.activeAssignments(teamId));
            }
        }
        throw new AssertionError("Missing team " + teamId);
    }

    private static cm2601.model.RescueIncident find(RescueCoordinator coordinator, String id) {
        return coordinator.incidents().stream()
                .filter(incident -> incident.getId().equals(id))
                .findFirst()
                .orElseThrow();
    }

    private static IncidentDraft draft(
            String animal,
            String condition,
            String location,
            int count,
            boolean danger,
            String risk,
            String special,
            LocalDateTime when
    ) {
        return new IncidentDraft(animal, condition, location, count, danger, risk, special,
                "Amara Silva", "+44 7700 900123", "public", when);
    }

    private static TeamDraft team(
            String id,
            List<String> categories,
            List<String> skills,
            List<String> equipment,
            int capacity,
            boolean unavailable,
            String area
    ) {
        return new TeamDraft(id, List.of("Amara Silva"), categories, skills, equipment, capacity, unavailable, area);
    }

    private static LocalDateTime time(int hour) {
        return LocalDateTime.of(2026, 12, 2, hour, 0);
    }
}
