package cm2601.persistence;

import cm2601.model.IncidentStatus;
import cm2601.model.TeamStatus;
import cm2601.service.IncidentDraft;
import cm2601.service.RescueCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SampleDataTest {

    @TempDir
    Path temp;

    @Test
    void sampleFilesLoadAndKeepTheDocumentedOrder() throws Exception {
        Files.copy(Path.of("data/teams.csv"), temp.resolve("teams.csv"));
        Files.copy(Path.of("data/incidents.csv"), temp.resolve("incidents.csv"));
        RescueCoordinator coordinator = new RescueCoordinator(temp);
        coordinator.load();

        assertEquals(5, coordinator.teams().size());
        assertEquals(10, coordinator.incidents().size());
        assertEquals(List.of("INC-0006", "INC-0007", "INC-0008"),
                coordinator.pending().stream().map(incident -> incident.getId()).toList());

        var beira = coordinator.incidents().stream().filter(incident -> incident.getId().equals("INC-0004")).findFirst().orElseThrow();
        assertEquals("Beira Lake, \"Slave Island\" bank", beira.getLocation());
        assertEquals(IncidentStatus.ASSIGNED, beira.getStatus());
        assertTrue(beira.getAnimal().handlingGuidance().contains("secure the wings"));

        var kandy = coordinator.incidents().stream().filter(incident -> incident.getId().equals("INC-0003")).findFirst().orElseThrow();
        assertEquals("+94 77 123 4567", kandy.getReporter().getContact());
        assertTrue(kandy.getSpecialRequirements().getNotes().contains("please bring a towel"));

        assertTrue(coordinator.searchTeams("INC-0006").getEligible().isEmpty());
        assertEquals("T04", coordinator.searchTeams("INC-0007").getEligible().get(0).getTeam().getTeamId());
        assertTrue(String.join(" ", coordinator.searchTeams("INC-0007").getExclusions()).contains("T05 is manually unavailable"));

        assertEquals(TeamStatus.UNAVAILABLE, teamStatus(coordinator, "T05"));
        assertEquals(TeamStatus.ASSIGNED, teamStatus(coordinator, "T01"));
        assertEquals(2, coordinator.activeAssignments("T02"));

        coordinator.reportIncident(new IncidentDraft(
                "bird", "abandoned", "Galle Fort rampart", 1, false, "low", "",
                "Nimal Perera", "+94 77 009 0999", "public", LocalDateTime.of(2026, 12, 3, 8, 0)));
        assertEquals("INC-0011", coordinator.incidents().get(10).getId());
    }

    @Test
    void equalScoreAndTimeBreaksTheTieByIncidentId() throws Exception {
        Files.writeString(temp.resolve("teams.csv"), """
                teamId,members,animalCategories,skills,equipment,maxSimultaneousIncidents,availability,area
                TEAM-A,Amara Silva,BIRD,,,2,available,
                """);
        Files.writeString(temp.resolve("incidents.csv"), """
                incidentId,reportedAt,animalCategory,condition,location,animalCount,immediateDanger,environmentalRisk,specialRequirements,reporterName,reporterContact,reporterRole,status,assignedTeamId
                INC-0002,2026-12-02T09:00:00,BIRD,TRAPPED,South bridge,1,true,LOW,,Noah Kim,+44 7700 900555,PUBLIC,PENDING_ASSIGNMENT,
                INC-0001,2026-12-02T09:00:00,BIRD,TRAPPED,North market,1,true,LOW,,Ruth Adeyemi,+44 7700 900777,STAFF,PENDING_ASSIGNMENT,
                """);
        RescueCoordinator coordinator = new RescueCoordinator(temp);
        coordinator.load();
        assertEquals(List.of("INC-0001", "INC-0002"),
                coordinator.pending().stream().map(incident -> incident.getId()).toList());
    }

    private static TeamStatus teamStatus(RescueCoordinator coordinator, String teamId) {
        return coordinator.teams().stream()
                .filter(team -> team.getTeamId().equals(teamId))
                .findFirst()
                .orElseThrow()
                .derivedStatus(coordinator.activeAssignments(teamId));
    }
}
