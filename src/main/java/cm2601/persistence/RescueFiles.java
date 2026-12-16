package cm2601.persistence;

import cm2601.exception.FilePersistenceException;
import cm2601.exception.InvalidCsvException;
import cm2601.exception.RescueSystemException;
import cm2601.model.AnimalCondition;
import cm2601.model.EnvironmentalRisk;
import cm2601.model.IncidentStatus;
import cm2601.model.PriorityAssessment;
import cm2601.model.Reporter;
import cm2601.model.ReporterRole;
import cm2601.model.RescueIncident;
import cm2601.model.RescueTeam;
import cm2601.service.Eligibility;
import cm2601.service.PriorityCalculator;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads and saves the two CSV files.
 * A missing pair of files is a first run. A file that exists but cannot be read is a failure.
 * Invalid rows fail the whole load. The source files are not rewritten during load.
 * Saves write a temporary file, then replace the real file. If the second replace fails,
 * the first file is put back from its backup so a crash does not leave a truncated CSV.
 */
public class RescueFiles {

    /**
     * Test seam. 0 does nothing. 1 fails the team-file replace. 2 fails the incident-file replace.
     * The application leaves this at 0.
     */
    static int failOnMoveNumber;

    private final PriorityCalculator calculator;

    public RescueFiles(PriorityCalculator calculator) {
        this.calculator = calculator;
    }

    public LoadedData load(Path incidentsPath, Path teamsPath) throws InvalidCsvException, FilePersistenceException {
        boolean incidentsExist = exists(incidentsPath);
        boolean teamsExist = exists(teamsPath);
        if (!incidentsExist && !teamsExist) {
            return new LoadedData(List.of(), List.of(), List.of(
                    "No CSV files were found in " + incidentsPath.getParent()
                            + ". This is a first run, not a failed read."
            ), true);
        }
        if (!incidentsExist || !teamsExist) {
            throw new FilePersistenceException(
                    "One data file is missing and the other is present ("
                            + incidentsPath.getFileName() + " exists=" + incidentsExist + ", "
                            + teamsPath.getFileName() + " exists=" + teamsExist
                            + "). The existing file was not replaced with empty data.");
        }
        requireRegularFile(incidentsPath);
        requireRegularFile(teamsPath);
        List<String> warnings = new ArrayList<>();
        warnLeftovers(incidentsPath, warnings);
        warnLeftovers(teamsPath, warnings);
        List<String> problems = new ArrayList<>();
        List<RescueTeam> teams = readTeams(teamsPath, problems);
        Map<String, RescueTeam> teamsById = new HashMap<>();
        for (RescueTeam team : teams) {
            teamsById.put(team.getTeamId(), team);
        }
        List<RescueIncident> incidents = readIncidents(incidentsPath, problems, teamsById, problems.stream().anyMatch(p -> p.startsWith(fileLabel(teamsPath))));
        if (!problems.isEmpty()) {
            throw new InvalidCsvException(problems);
        }
        return new LoadedData(teams, incidents, warnings, false);
    }

    public void save(Path incidentsPath, Path teamsPath, List<RescueIncident> incidents, List<RescueTeam> teams)
            throws FilePersistenceException {
        byte[] teamBytes = teamsCsv(teams).getBytes(StandardCharsets.UTF_8);
        byte[] incidentBytes = incidentsCsv(incidents).getBytes(StandardCharsets.UTF_8);
        replaceBoth(teamsPath, teamBytes, incidentsPath, incidentBytes);
    }

    public void writeText(Path path, String text) throws FilePersistenceException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        Path temporary = temporary(path);
        Path backup = sibling(path, ".bak");
        boolean existed = Files.isRegularFile(path);
        boolean moved = false;
        try {
            ensureParent(path);
            writeForced(temporary, bytes);
            if (existed) {
                Files.copy(path, backup, StandardCopyOption.REPLACE_EXISTING);
            }
            moveReplace(temporary, path, 0);
            moved = true;
            Files.deleteIfExists(backup);
        } catch (IOException ex) {
            if (moved) {
                restore(path, backup, existed);
            } else if (!existed) {
                deleteQuietly(backup);
            }
            throw new FilePersistenceException("Could not write " + path + ". " + ex.getMessage(), ex);
        } finally {
            deleteQuietly(temporary);
        }
    }

    private List<RescueTeam> readTeams(Path path, List<String> problems)
            throws FilePersistenceException, InvalidCsvException {
        List<CsvRecord> records = readRecords(path);
        if (records.isEmpty()) {
            problems.add(fileLabel(path) + ": the file has no header row.");
            return List.of();
        }
        boolean legacyAvailability = headersMatch(records.get(0), CsvSchemas.LEGACY_TEAM_HEADERS);
        if (!legacyAvailability && !headersMatch(records.get(0), CsvSchemas.TEAM_HEADERS)) {
            problems.add(fileLabel(path) + " line " + records.get(0).getLineNumber()
                    + ": header must be " + String.join(",", CsvSchemas.TEAM_HEADERS) + ".");
            return List.of();
        }
        List<RescueTeam> teams = new ArrayList<>();
        Map<String, Integer> seen = new HashMap<>();
        for (int i = 1; i < records.size(); i++) {
            CsvRecord record = records.get(i);
            String where = fileLabel(path) + " line " + record.getLineNumber();
            if (record.getColumns().size() != CsvSchemas.TEAM_HEADERS.size()) {
                problems.add(where + ": expected " + CsvSchemas.TEAM_HEADERS.size()
                        + " columns but found " + record.getColumns().size() + ".");
                continue;
            }
            String teamId = record.get(0).trim();
            if (seen.containsKey(teamId)) {
                problems.add(where + ": duplicate team ID " + teamId + " (first used on line " + seen.get(teamId) + ").");
                continue;
            }
            seen.put(teamId, record.getLineNumber());
            String availabilityCell = record.get(6).trim().toLowerCase(java.util.Locale.ROOT);
            boolean blocked;
            if (legacyAvailability) {
                if (!CsvSchemas.isBoolean(availabilityCell)) {
                    problems.add(where + ": availability must be available or unavailable.");
                    continue;
                }
                blocked = CsvSchemas.parseBoolean(availabilityCell);
            } else if (!CsvSchemas.isAvailability(availabilityCell)) {
                problems.add(where + ": availability must be available or unavailable.");
                continue;
            } else {
                blocked = CsvSchemas.unavailableFromAvailability(availabilityCell);
            }
            int max;
            try {
                max = Integer.parseInt(record.get(5).trim());
            } catch (NumberFormatException ex) {
                problems.add(where + ": maxSimultaneousIncidents must be a whole number.");
                continue;
            }
            List<String> members = CsvSchemas.splitPipes(record.get(1));
            List<String> categories = CsvSchemas.splitPipes(record.get(2));
            List<String> skills = CsvSchemas.splitPipes(record.get(3));
            List<String> equipment = CsvSchemas.splitPipes(record.get(4));
            if (hasBlankItem(members) || hasBlankItem(categories) || hasBlankItem(skills) || hasBlankItem(equipment)) {
                problems.add(where + ": a list contains an empty item. Separate items with | and do not leave a trailing |.");
                continue;
            }
            try {
                teams.add(RescueTeam.create(
                        teamId,
                        members,
                        categories,
                        skills,
                        equipment,
                        max,
                        blocked,
                        record.get(7)
                ));
            } catch (RescueSystemException ex) {
                problems.add(where + ": " + ex.getMessage());
            }
        }
        return teams;
    }

    private List<RescueIncident> readIncidents(
            Path path,
            List<String> problems,
            Map<String, RescueTeam> teamsById,
            boolean teamFileAlreadyFailed
    ) throws FilePersistenceException, InvalidCsvException {
        List<CsvRecord> records = readRecords(path);
        if (records.isEmpty()) {
            problems.add(fileLabel(path) + ": the file has no header row.");
            return List.of();
        }
        boolean legacyIncidents = headersMatch(records.get(0), CsvSchemas.LEGACY_INCIDENT_HEADERS);
        if (!legacyIncidents && !headersMatch(records.get(0), CsvSchemas.INCIDENT_HEADERS)) {
            problems.add(fileLabel(path) + " line " + records.get(0).getLineNumber()
                    + ": header must be " + String.join(",", CsvSchemas.INCIDENT_HEADERS) + ".");
            return List.of();
        }
        int expectedColumns = legacyIncidents
                ? CsvSchemas.LEGACY_INCIDENT_HEADERS.size()
                : CsvSchemas.INCIDENT_HEADERS.size();
        List<RescueIncident> incidents = new ArrayList<>();
        Map<String, Integer> seen = new HashMap<>();
        for (int i = 1; i < records.size(); i++) {
            CsvRecord record = records.get(i);
            String where = fileLabel(path) + " line " + record.getLineNumber();
            if (record.getColumns().size() != expectedColumns) {
                problems.add(where + ": expected " + expectedColumns
                        + " columns but found " + record.getColumns().size() + ".");
                continue;
            }
            String id = record.get(0).trim();
            if (seen.containsKey(id)) {
                problems.add(where + ": duplicate incident ID " + id + " (first used on line " + seen.get(id) + ").");
                continue;
            }
            seen.put(id, record.getLineNumber());
            if (!CsvSchemas.isBoolean(record.get(6).trim())) {
                problems.add(where + ": immediateDanger must be true or false.");
                continue;
            }
            int animalCount;
            try {
                animalCount = Integer.parseInt(record.get(5).trim());
            } catch (NumberFormatException ex) {
                problems.add(where + ": animalCount must be a whole number.");
                continue;
            }
            java.time.LocalDateTime reportedAt;
            try {
                reportedAt = CsvSchemas.parseTime(record.get(1).trim());
            } catch (DateTimeParseException ex) {
                problems.add(where + ": reportedAt must use yyyy-MM-ddTHH:mm:ss.");
                continue;
            }
            try {
                int afterRisk = legacyIncidents ? 0 : 1;
                String roleText = legacyIncidents ? record.get(11).trim() : "";
                ReporterRole role = roleText.isEmpty() ? ReporterRole.PUBLIC : ReporterRole.parse(roleText);
                Reporter reporter = Reporter.create(record.get(9 + afterRisk), record.get(10 + afterRisk), role);
                IncidentStatus status = IncidentStatus.parse(record.get(12));
                String teamId = record.get(13).trim();
                PriorityAssessment assessment = calculator.assess(
                        AnimalCondition.parse(record.get(3)),
                        CsvSchemas.parseBoolean(record.get(6).trim()),
                        animalCount,
                        EnvironmentalRisk.parse(record.get(7))
                );
                RescueIncident incident = RescueIncident.create(
                        id,
                        reportedAt,
                        record.get(2),
                        record.get(3),
                        record.get(4),
                        animalCount,
                        CsvSchemas.parseBoolean(record.get(6).trim()),
                        record.get(7),
                        record.get(8 + afterRisk),
                        reporter,
                        status,
                        teamId,
                        assessment
                );
                if (!teamId.isEmpty() && !teamsById.containsKey(teamId)) {
                    problems.add(where + ": assigned team '" + teamId + "' does not exist.");
                } else if (!teamFileAlreadyFailed && incident.getStatus().isActive() && !teamId.isEmpty()) {
                    Eligibility.Decision decision = Eligibility.compatibility(incident, teamsById.get(teamId));
                    if (!decision.isEligible()) {
                        problems.add(where + ": saved assignment is not possible. " + decision.getMessage());
                    }
                }
                incidents.add(incident);
            } catch (RescueSystemException ex) {
                problems.add(where + ": " + ex.getMessage());
            }
        }
        if (!teamFileAlreadyFailed) {
            Map<String, Integer> active = new HashMap<>();
            for (RescueIncident incident : incidents) {
                if (incident.getStatus().isActive()) {
                    active.merge(incident.getAssignedTeamId(), 1, Integer::sum);
                }
            }
            for (RescueTeam team : teamsById.values()) {
                int count = active.getOrDefault(team.getTeamId(), 0);
                if (count > team.getMaxSimultaneousIncidents()) {
                    problems.add(fileLabel(path) + ": team " + team.getTeamId() + " has " + count
                            + " active incidents but its maximum is " + team.getMaxSimultaneousIncidents() + ".");
                }
            }
        } else {
            problems.add(fileLabel(path) + ": team links were not fully checked because the team file has errors.");
        }
        return incidents;
    }

    private String teamsCsv(List<RescueTeam> teams) {
        List<List<String>> rows = new ArrayList<>();
        for (RescueTeam team : teams) {
            rows.add(List.of(
                    team.getTeamId(),
                    CsvSchemas.joinPipes(team.getMembers()),
                    pipeNames(team.getAnimalCategories(), false),
                    pipeNames(team.getSkills(), false),
                    pipeNames(team.getEquipment(), false),
                    Integer.toString(team.getMaxSimultaneousIncidents()),
                    CsvSchemas.availabilityLabel(team.isManuallyUnavailable()),
                    team.getArea()
            ));
        }
        return CsvWriter.write(CsvSchemas.TEAM_HEADERS, rows);
    }

    private String incidentsCsv(List<RescueIncident> incidents) {
        List<List<String>> rows = new ArrayList<>();
        for (RescueIncident incident : incidents) {
            rows.add(List.of(
                    incident.getId(),
                    CsvSchemas.formatTime(incident.getReportedAt()),
                    incident.getAnimal().getCategory().name(),
                    incident.getCondition().name(),
                    incident.getLocation(),
                    Integer.toString(incident.getAnimalCount()),
                    Boolean.toString(incident.isImmediateDanger()),
                    incident.getEnvironmentalRisk().name(),
                    pipeNames(incident.getSpecialRequirements().getSkills(), true),
                    incident.getSpecialRequirements().getRawText(),
                    incident.getReporter().getName(),
                    incident.getReporter().getContact(),
                    incident.getStatus().name(),
                    incident.getAssignedTeamId()
            ));
        }
        return CsvWriter.write(CsvSchemas.INCIDENT_HEADERS, rows);
    }

    private static String pipeNames(Iterable<?> items, boolean sorted) {
        List<String> names = new ArrayList<>();
        for (Object item : items) {
            names.add(item.toString());
        }
        if (sorted) {
            names.sort(String::compareTo);
        }
        return CsvSchemas.joinPipes(names);
    }

    private List<CsvRecord> readRecords(Path path) throws FilePersistenceException, InvalidCsvException {
        try {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            return CsvParser.parse(fileLabel(path), text);
        } catch (IOException ex) {
            throw new FilePersistenceException(
                    "Could not read " + path + ". The file was not replaced. " + ex.getMessage(), ex);
        }
    }

    private void replaceBoth(Path firstPath, byte[] firstBytes, Path secondPath, byte[] secondBytes)
            throws FilePersistenceException {
        Path firstTmp = temporary(firstPath);
        Path secondTmp = temporary(secondPath);
        Path firstBak = sibling(firstPath, ".bak");
        Path secondBak = sibling(secondPath, ".bak");
        boolean firstExisted = Files.isRegularFile(firstPath);
        boolean secondExisted = Files.isRegularFile(secondPath);
        int completedMoves = 0;
        try {
            ensureParent(firstPath);
            ensureParent(secondPath);
            writeForced(firstTmp, firstBytes);
            writeForced(secondTmp, secondBytes);
            if (firstExisted) {
                Files.copy(firstPath, firstBak, StandardCopyOption.REPLACE_EXISTING);
            }
            if (secondExisted) {
                Files.copy(secondPath, secondBak, StandardCopyOption.REPLACE_EXISTING);
            }
            moveReplace(firstTmp, firstPath, 1);
            completedMoves = 1;
            moveReplace(secondTmp, secondPath, 2);
            completedMoves = 2;
            deleteQuietly(firstBak);
            deleteQuietly(secondBak);
        } catch (IOException ex) {
            if (completedMoves >= 1) {
                restore(firstPath, firstBak, firstExisted);
            }
            if (completedMoves >= 2) {
                restore(secondPath, secondBak, secondExisted);
            }
            throw new FilePersistenceException(
                    "Could not save the CSV files. A failed save does not count as saved. " + ex.getMessage(), ex);
        } finally {
            deleteQuietly(firstTmp);
            deleteQuietly(secondTmp);
        }
    }

    private static void restore(Path target, Path backup, boolean existedBefore) {
        try {
            if (existedBefore && Files.exists(backup)) {
                moveReplace(backup, target, 0);
            } else if (!existedBefore) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not restore " + target + " after a failed save.", ex);
        }
    }

    private static void moveReplace(Path source, Path target, int moveNumber) throws IOException {
        if (moveNumber != 0 && failOnMoveNumber == moveNumber) {
            throw new IOException("Simulated save failure before replacing " + target.getFileName());
        }
        if (Files.exists(target)) {
            // Write into the existing file. A rename leaves an open editor showing the old copy.
            writeForced(target, Files.readAllBytes(source));
            Files.deleteIfExists(source);
            return;
        }
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ex) {
            replaceByCopy(source, target);
        } catch (AccessDeniedException | FileAlreadyExistsException ex) {
            replaceByCopy(source, target);
        }
    }

    /**
     * Used when a rename onto the open CSV is refused. The bytes are written into the existing file
     * so a team registration still reaches teams.csv.
     */
    private static void replaceByCopy(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (AccessDeniedException | FileAlreadyExistsException ex) {
            Files.write(target, Files.readAllBytes(source),
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try (FileChannel channel = FileChannel.open(target, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            Files.deleteIfExists(source);
        }
    }

    private static Path temporary(Path path) {
        return path.resolveSibling(path.getFileName().toString() + "." + ProcessHandle.current().pid() + ".tmp");
    }

    private static void writeForced(Path path, byte[] bytes) throws IOException {
        Files.write(path, bytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
    }

    private static void ensureParent(Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent == null) {
            throw new IOException("There is no folder for " + path);
        }
        if (Files.exists(parent) && !Files.isDirectory(parent)) {
            throw new IOException(parent + " is not a folder, so " + path.getFileName() + " cannot be written.");
        }
        Files.createDirectories(parent);
    }

    private static boolean exists(Path path) throws FilePersistenceException {
        try {
            return Files.exists(path);
        } catch (SecurityException ex) {
            throw new FilePersistenceException("Could not check " + path + ". " + ex.getMessage(), ex);
        }
    }

    private static void requireRegularFile(Path path) throws FilePersistenceException {
        if (!Files.isRegularFile(path)) {
            throw new FilePersistenceException(path + " exists but is not a readable file. It was not replaced.");
        }
    }

    private static void warnLeftovers(Path path, List<String> warnings) {
        if (Files.exists(sibling(path, ".tmp"))) {
            warnings.add(path.getFileName() + ": a temporary file was left from an unfinished save and was ignored.");
        }
        if (Files.exists(sibling(path, ".bak"))) {
            warnings.add(path.getFileName()
                    + ": a backup file was left from an earlier save. The main file was loaded and the backup was not deleted.");
        }
    }

    private static boolean headersMatch(CsvRecord header, List<String> expected) {
        return header.getColumns().equals(expected);
    }

    private static boolean hasBlankItem(List<String> items) {
        for (String item : items) {
            if (item.isBlank()) {
                return true;
            }
        }
        return false;
    }

    private static String fileLabel(Path path) {
        return path.getFileName().toString();
    }

    private static Path sibling(Path path, String suffix) {
        return path.resolveSibling(path.getFileName().toString() + suffix);
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // The caller already has the original failure.
        }
    }
}
