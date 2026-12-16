package cm2601.persistence;

import cm2601.exception.FilePersistenceException;
import cm2601.exception.InvalidCsvException;
import cm2601.model.IncidentStatus;
import cm2601.service.IncidentDraft;
import cm2601.service.RescueCoordinator;
import cm2601.service.TeamDraft;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvPersistenceTest {

    @TempDir
    Path temp;

    @Test
    void parserKeepsCommasQuotesAndNewlinesInsideFields() throws Exception {
        String location = "South warehouse, \"Dockside\" yard";
        String note = "line one\nline two";
        String csv = "name,notes\n" + CsvWriter.formatField(location) + "," + CsvWriter.formatField(note) + "\n";
        List<CsvRecord> records = CsvParser.parse("sample.csv", csv.replace("\n", "\r\n"));
        assertEquals(2, records.size());
        assertEquals(location, records.get(1).get(0));
        assertEquals(note, records.get(1).get(1));
        assertThrows(InvalidCsvException.class, () -> CsvParser.parse("broken.csv", "a,b\n\"not closed"));
    }

    @Test
    void roundTripPreservesContactLocationAndSpecialRequirements() throws Exception {
        RescueCoordinator coordinator = start(temp);
        coordinator.registerTeam(new TeamDraft(
                "TEAM-A",
                List.of("Silva, Amara", "Jonah Patel"),
                List.of("bird", "mammal"),
                List.of(" Bird   Handling ", "first aid"),
                List.of("animal carrier"),
                2,
                false,
                "North"
        ));
        String location = "South warehouse, \"Dockside\" yard\nunit 2";
        String special = "skill: climbing, equipment: animal carrier, note: nest, please bring a towel";
        coordinator.reportIncident(new IncidentDraft(
                "bird", "injured", location, 2, true, "high", special,
                "Amara Silva", "+94 77 123 4567", "staff",
                LocalDateTime.of(2026, 12, 2, 9, 15, 0)
        ));

        RescueCoordinator reloaded = start(temp);
        assertEquals(1, reloaded.teams().size());
        assertEquals(List.of("Silva, Amara", "Jonah Patel"), reloaded.teams().get(0).getMembers());
        assertTrue(reloaded.teams().get(0).getSkills().contains(cm2601.model.Skill.parseForIncident("bird handling")));
        var incident = reloaded.incidents().get(0);
        assertEquals(location, incident.getLocation());
        assertEquals("+94 77 123 4567", incident.getReporter().getContact());
        assertEquals(special, incident.getSpecialRequirements().getRawText());
        assertEquals(110, incident.getPriorityScore());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, incident.getStatus());
    }

    @Test
    void invalidRowsFailTheLoadAndDoNotChangeTheFile() throws Exception {
        Path incidents = temp.resolve("incidents.csv");
        Path teams = temp.resolve("teams.csv");
        Files.writeString(teams, """
                teamId,members,animalCategories,skills,equipment,maxSimultaneousIncidents,availability,area
                TEAM-A,Amara Silva,BIRD,,,1,available,
                """);
        String badIncidents = """
                incidentId,reportedAt,animalCategory,condition,location,animalCount,immediateDanger,environmentalRisk,specialRequirements,reporterName,reporterContact,reporterRole,status,assignedTeamId
                INC-0001,2026-12-01T09:00:00,FISH,INJURED,North roof,1,true,HIGH,,Amara Silva,+44 7700 900123,PUBLIC,PENDING_ASSIGNMENT,
                INC-0001,2026-12-01T10:00:00,BIRD,INJURED,North roof,1,true,HIGH,,Amara Silva,+44 7700 900123,PUBLIC,PENDING_ASSIGNMENT,
                """;
        Files.writeString(incidents, badIncidents);
        byte[] before = Files.readAllBytes(incidents);
        RescueCoordinator coordinator = new RescueCoordinator(temp);
        InvalidCsvException error = assertThrows(InvalidCsvException.class, coordinator::load);
        String message = error.getMessage();
        assertTrue(message.contains("incidents.csv"));
        assertTrue(message.contains("FISH") || message.contains("not supported"));
        assertTrue(message.contains("duplicate incident ID INC-0001"));
        assertArrayEquals(before, Files.readAllBytes(incidents));
        assertEquals(badIncidents, Files.readString(incidents, StandardCharsets.UTF_8));
    }

    @Test
    void impossibleAssignmentAndMissingFileAreNotSilent() throws Exception {
        writeTeam();
        Files.writeString(temp.resolve("incidents.csv"), """
                incidentId,reportedAt,animalCategory,condition,location,animalCount,immediateDanger,environmentalRisk,specialRequirements,reporterName,reporterContact,reporterRole,status,assignedTeamId
                INC-0001,2026-12-01T09:00:00,BIRD,INJURED,North roof,1,true,HIGH,,Amara Silva,+44 7700 900123,PUBLIC,ASSIGNED,TEAM-A
                INC-0002,2026-12-01T10:00:00,BIRD,TRAPPED,South yard,1,false,LOW,,Jonah Patel,+44 7700 900124,PUBLIC,ASSIGNED,TEAM-A
                """);
        byte[] before = Files.readAllBytes(temp.resolve("incidents.csv"));
        assertThrows(InvalidCsvException.class, () -> new RescueCoordinator(temp).load());
        assertArrayEquals(before, Files.readAllBytes(temp.resolve("incidents.csv")));

        Path half = temp.resolve("half");
        Files.createDirectories(half);
        Files.writeString(half.resolve("teams.csv"), "teamId\n");
        byte[] teamBefore = Files.readAllBytes(half.resolve("teams.csv"));
        assertThrows(FilePersistenceException.class, () -> new RescueCoordinator(half).load());
        assertArrayEquals(teamBefore, Files.readAllBytes(half.resolve("teams.csv")));
    }

    @Test
    void failedReplaceLeavesTheOriginalFilesUntouched() throws Exception {
        RescueCoordinator coordinator = start(temp);
        coordinator.registerTeam(new TeamDraft(
                "TEAM-A", List.of("Amara Silva"), List.of("bird"), List.of(), List.of(), 2, false, ""));
        coordinator.reportIncident(new IncidentDraft(
                "bird", "injured", "North roof", 1, false, "low", "",
                "Amara Silva", "+44 7700 900123", "public", LocalDateTime.of(2026, 12, 2, 9, 0)));
        byte[] incidentsBefore = Files.readAllBytes(temp.resolve("incidents.csv"));
        byte[] teamsBefore = Files.readAllBytes(temp.resolve("teams.csv"));
        RescueFiles.failOnMoveNumber = 2;
        try {
            assertThrows(FilePersistenceException.class, () -> coordinator.reportIncident(new IncidentDraft(
                    "mammal", "injured", "Central park", 1, true, "high", "",
                    "Leah Costa", "+44 7700 900999", "staff", LocalDateTime.of(2026, 12, 2, 11, 0))));
        } finally {
            RescueFiles.failOnMoveNumber = 0;
        }
        assertArrayEquals(incidentsBefore, Files.readAllBytes(temp.resolve("incidents.csv")));
        assertArrayEquals(teamsBefore, Files.readAllBytes(temp.resolve("teams.csv")));
        assertEquals(1, coordinator.incidents().size());
        assertEquals("INC-0001", coordinator.incidents().get(0).getId());
    }

    @Test
    void availabilityChangeIsWrittenIntoTheTeamFile() throws Exception {
        RescueCoordinator coordinator = start(temp);
        coordinator.registerTeam(new TeamDraft(
                "T00", List.of("Amara Silva"), List.of("bird"), List.of(), List.of(), 2, false, "North"));
        coordinator.setManuallyUnavailable("T00", true);
        String saved = Files.readString(temp.resolve("teams.csv"));
        assertTrue(saved.contains("T00"));
        assertTrue(saved.contains(",unavailable,"));
        RescueCoordinator reloaded = start(temp);
        assertTrue(reloaded.teams().get(0).isManuallyUnavailable());
    }

    private void writeTeam() throws Exception {
        Files.writeString(temp.resolve("teams.csv"), """
                teamId,members,animalCategories,skills,equipment,maxSimultaneousIncidents,availability,area
                TEAM-A,Amara Silva,BIRD,,,1,available,
                """);
    }

    private RescueCoordinator start(Path directory) throws Exception {
        RescueCoordinator coordinator = new RescueCoordinator(directory);
        coordinator.load();
        return coordinator;
    }
}
