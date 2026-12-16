package cm2601.ui;

import cm2601.exception.AssignmentRejectedException;
import cm2601.exception.FilePersistenceException;
import cm2601.exception.InvalidAnimalTypeException;
import cm2601.exception.InvalidPriorityDataException;
import cm2601.exception.InvalidReportException;
import cm2601.exception.InvalidTeamException;
import cm2601.exception.MissingEquipmentException;
import cm2601.exception.MissingLocationException;
import cm2601.exception.RescueSystemException;
import cm2601.exception.UnavailableTeamException;
import cm2601.model.IncidentStatus;
import cm2601.model.Reporter;
import cm2601.model.RescueIncident;
import cm2601.model.RescueTeam;
import cm2601.model.SpecialRequirements;
import cm2601.model.TeamStatus;
import cm2601.service.BatchResult;
import cm2601.service.IncidentDraft;
import cm2601.service.IncidentManager;
import cm2601.service.MatchResult;
import cm2601.service.RescueCoordinator;
import cm2601.service.TeamDraft;
import cm2601.service.TeamMatch;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Scanner;

/**
 * Console menu. It collects input and prints results.
 * Validation and assignment rules live in the coordinator, not in this class.
 */
public class ConsoleApp {

    private static final List<String> EQUIPMENT_OPTIONS = List.of(
            "Ladder",
            "Ropes",
            "Fire Extinguisher",
            "Animal carrier",
            "Net",
            "Protective gloves",
            "First Aid box",
            "Boat",
            "Snake hook",
            "Tranquilizer darts",
            "Transport crate",
            "Torch",
            "Climbing equipment"
    );

    private final RescueCoordinator coordinator;
    private final Scanner scanner;
    private final java.io.PrintStream out;
    private boolean running = true;

    public ConsoleApp(RescueCoordinator coordinator, Scanner scanner, java.io.PrintStream out) {
        this.coordinator = coordinator;
        this.scanner = scanner;
        this.out = out;
    }

    public void run() {
        printBanner();
        while (running) {
            printMainMenu();
            String choice;
            try {
                choice = readLine("Choose an option: ").trim();
            } catch (InputEnded ended) {
                if (ended.leaveApplication) {
                    break;
                }
                out.println("Enter a number from the menu, or 0 to save and exit.");
                continue;
            }
            switch (choice) {
                case "1" -> runRoleMenu(Role.REPORTER);
                case "2" -> runRoleMenu(Role.COORDINATOR);
                case "3" -> runRoleMenu(Role.RESCUE_TEAM);
                case "0" -> running = false;
                default -> out.println("Enter a number from the menu, or 0 to save and exit.");
            }
        }
        try {
            coordinator.save();
            out.println("Data saved.");
        } catch (FilePersistenceException ex) {
            out.println("Data was NOT saved on exit. " + ex.getMessage());
        }
        out.println("Goodbye.");
    }

    private void runRoleMenu(Role role) {
        while (running) {
            printRoleMenu(role);
            String choice;
            try {
                choice = readLine("Choose an option: ").trim();
            } catch (InputEnded ended) {
                if (ended.leaveApplication) {
                    running = false;
                    return;
                }
                out.println("Enter a number from the menu, or 0 to go back.");
                continue;
            }
            if ("0".equals(choice)) {
                return;
            }
            boolean acted = dispatch(role, choice);
            if (!acted) {
                out.println("Enter a number from the menu, or 0 to go back.");
            } else if (running) {
                out.println();
            }
        }
    }

    private boolean dispatch(Role role, String choice) {
        try {
            switch (role) {
                case REPORTER -> {
                    switch (choice) {
                        case "1" -> reportIncident(false);
                        case "2" -> viewIncidentDetails();
                        default -> {
                            return false;
                        }
                    }
                }
                case RESCUE_TEAM -> {
                    switch (choice) {
                        case "1" -> updateStatus();
                        case "2" -> viewIncidentDetails();
                        default -> {
                            return false;
                        }
                    }
                }
                case COORDINATOR -> {
                    switch (choice) {
                        case "1" -> reportIncident(true);
                        case "2" -> viewIncidents();
                        case "3" -> registerTeam();
                        case "4" -> viewTeams();
                        case "5" -> viewPendingIncidents();
                        case "6" -> assignTeam();
                        case "7" -> updateStatus();
                        case "8" -> exportReport();
                        case "9" -> processConcurrently();
                        case "10" -> changeAvailability();
                        default -> {
                            return false;
                        }
                    }
                }
            }
            return true;
        } catch (InputEnded ended) {
            if (ended.leaveApplication) {
                running = false;
            } else {
                out.println("Cancelled. Returning to the menu.");
            }
        } catch (InvalidAnimalTypeException ex) {
            out.println("Invalid animal type: " + ex.getMessage());
        } catch (InvalidPriorityDataException ex) {
            out.println("Invalid priority information: " + ex.getMessage());
        } catch (MissingLocationException ex) {
            out.println("Missing location: " + ex.getMessage());
        } catch (InvalidTeamException ex) {
            out.println("Invalid team: " + ex.getMessage());
        } catch (UnavailableTeamException ex) {
            out.println("Team unavailable: " + ex.getMessage());
        } catch (MissingEquipmentException ex) {
            out.println("Missing equipment: " + ex.getMessage());
        } catch (AssignmentRejectedException ex) {
            out.println("Assignment not made: " + ex.getMessage());
        } catch (InvalidReportException ex) {
            out.println("Invalid report: " + ex.getMessage());
        } catch (FilePersistenceException ex) {
            out.println("File error. The last change was NOT saved. " + ex.getMessage());
        } catch (RescueSystemException ex) {
            out.println(ex.getMessage());
        } catch (RuntimeException ex) {
            out.println("Unexpected problem (" + ex.getClass().getSimpleName() + "): " + ex.getMessage());
        }
        return true;
    }

    private void printBanner() {
        int teams = coordinator.teams().size();
        int incidents = coordinator.incidents().size();
        out.println();
        out.println("Loaded " + teams + " teams and " + incidents + " incidents");
        if (coordinator.isFirstRun()) {
            out.println("Files are created on the first save.");
        }
        out.println();
    }

    private void printMainMenu() {
        out.println("===== MAIN MENU =====");
        out.println("1. Reporter");
        out.println("2. Rescue Coordinator");
        out.println("3. Rescue Team");
        out.println("0. Save and exit");
    }

    private void printRoleMenu(Role role) {
        switch (role) {
            case REPORTER -> {
                out.println("----- REPORTER -----");
                out.println("1. Report an incident");
                out.println("2. View incident details");
            }
            case COORDINATOR -> {
                out.println("----- RESCUE COORDINATOR -----");
                out.println("1. Report an incident (phone call)");
                out.println("2. View all incidents (Critical first)");
                out.println("3. Register a rescue team");
                out.println("4. View all teams");
                out.println("5. View pending incidents");
                out.println("6. Assign a team to an incident");
                out.println("7. Update an incident status");
                out.println("8. Generate the report file");
                out.println("9. Process a batch of reports");
                out.println("10. Change team availability");
            }
            case RESCUE_TEAM -> {
                out.println("----- RESCUE TEAM -----");
                out.println("1. Update an incident status");
                out.println("2. View incident details");
            }
        }
        out.println("0. Back");
    }

    private void reportIncident(boolean phoneCall) throws InputEnded, InvalidAnimalTypeException, InvalidPriorityDataException,
            MissingLocationException, InvalidReportException, FilePersistenceException {
        out.println();
        out.println(phoneCall ? "--- REPORT AN INCIDENT (PHONE CALL) ---" : "--- REPORT AN INCIDENT ---");
        out.println("Type back at any prompt to cancel.");
        out.println("Animal type: 1. Bird  2. Mammal  3. Reptile");
        String animal = switch (readChoice("Choose (1-3): ", 3)) {
            case 1 -> "BIRD";
            case 2 -> "MAMMAL";
            default -> "REPTILE";
        };
        String species = readSpecies();
        out.println("Condition: 1. Injured  2. Trapped  3. Displaced  4. Abandoned");
        String condition = switch (readChoice("Choose (1-4): ", 4)) {
            case 1 -> "INJURED";
            case 2 -> "TRAPPED";
            case 3 -> "DISPLACED";
            default -> "ABANDONED";
        };
        int count = readBoundedInt("Number of animals (1-100): ", 1, 100,
                "Number of animals must be a whole number from 1 to 100.");
        boolean danger = readYesNo("Is the animal in immediate danger? (y/n): ");
        String place = readValid("Approximate location (address or landmark): ", RescueIncident::requireLocation);
        String area = readOptional("Area (city or district): ");
        boolean areaInLocation = !area.isBlank() && place.length() + area.length() + 2 <= 160;
        String location = areaInLocation ? place + ", " + area : place;
        out.println("Location risk: 1. Low  2. Medium  3. High");
        String risk = switch (readChoice("Choose (1-3): ", 3)) {
            case 1 -> "LOW";
            case 2 -> "MEDIUM";
            default -> "HIGH";
        };
        List<String> skills = readOptions("Skills", SpecialRequirements.EXAMPLE_SKILLS);
        List<String> equipment = readOptions("Equipment", EQUIPMENT_OPTIONS);
        String name = readValid("Your name: ", Reporter::requireName);
        String contact = readPhone();
        String email = readEmail();
        String role = "PUBLIC";
        String areaNote = !area.isBlank() && !areaInLocation ? area : "";
        String special = specialRequirementsText(skills, equipment, species, email, areaNote);
        RescueIncident incident = coordinator.reportIncident(new IncidentDraft(
                animal, condition, location, count, danger, risk, special, name, contact, role, null));
        out.println("Incident reported! ID: " + incident.getId()
                + " | Priority: " + incident.getPriorityLevel().label().toUpperCase(Locale.ROOT)
                + " (" + incident.getPriorityScore() + ")");
    }

    private void viewIncidents() {
        List<RescueIncident> incidents = coordinator.incidents();
        incidents.sort(IncidentManager.PRIORITY_ORDER);
        printIncidents("--- INCIDENTS (highest priority first) ---", incidents, "No incidents are recorded.");
    }

    private void viewIncidentDetails() throws InputEnded {
        out.println();
        out.println("--- VIEW INCIDENT DETAILS ---");
        out.println("Type back at any prompt to cancel.");
        String incidentId = readRequired("Incident ID (for example INC-0001): ").trim().toUpperCase(Locale.ROOT);
        RescueIncident incident = findIncident(incidentId);
        if (incident == null) {
            out.println("No incident with ID " + incidentId + ".");
            return;
        }
        printIncident(incident);
    }

    private void registerTeam() throws InputEnded, InvalidTeamException, FilePersistenceException {
        out.println();
        out.println("--- REGISTER A RESCUE TEAM ---");
        out.println("Type back at any prompt to cancel.");
        String teamId = readTeamId(false);
        List<String> members = readTeamMembers();
        List<String> categories = readAnimalTypes();
        List<String> skills = readOptions("Skills", SpecialRequirements.EXAMPLE_SKILLS);
        List<String> equipment = readOptions("Equipment", EQUIPMENT_OPTIONS);
        int max = readBoundedInt("Maximum incidents at the same time (1-10): ", 1, 10,
                "Please enter a number from 1 to 10.");
        String area = readOptional("Operating area (city or district): ");
        out.println("Availability: 1. Available  2. Unavailable");
        boolean unavailable = readChoice("Choose (1-2): ", 2) == 2;
        RescueTeam team = coordinator.registerTeam(new TeamDraft(
                teamId, members, categories, skills, equipment, max, unavailable, area));
        out.println("Team " + team.getTeamId() + " registered!");
    }

    private String readTeamId(boolean mustAlreadyExist) throws InputEnded {
        while (true) {
            String id = readRequired("Team ID (for example T01): ").trim().toUpperCase(Locale.ROOT);
            if (!id.matches("T\\d{2}")) {
                out.println("Team ID must use the T01 format, such as T01 or T56.");
                continue;
            }
            boolean taken = teamIdTaken(id);
            if (mustAlreadyExist && !taken) {
                out.println("No team with ID " + id + ".");
                continue;
            }
            if (!mustAlreadyExist && taken) {
                out.println("Team ID " + id + " is already used. Please try another.");
                continue;
            }
            return id;
        }
    }

    private boolean teamIdTaken(String id) {
        return findTeam(id) != null;
    }

    private List<String> readTeamMembers() throws InputEnded {
        List<String> members = new ArrayList<>();
        Set<String> memberIds = new java.util.LinkedHashSet<>();
        int number = 1;
        while (true) {
            out.println("--- Member " + number + " ---");
            String memberId = readMemberId(memberIds);
            String name = readValid("Name: ", Reporter::requireName);
            String phone = readPhone();
            String email = readEmail();
            String role = readRequired("Role (for example Leader, Driver, Handler): ");
            members.add(memberRecord(name, memberId, phone, email, role));
            memberIds.add(memberId.toLowerCase(Locale.ROOT));
            out.println(name + " added.");
            if (!readYesNo("Add another member? (y/n): ")) {
                return members;
            }
            number++;
        }
    }

    private String readMemberId(Set<String> usedIds) throws InputEnded {
        while (true) {
            String id = readRequired("Member ID (for example M01): ").trim().toUpperCase(Locale.ROOT);
            if (!id.matches("M\\d{2}")) {
                out.println("Member ID must use the M01 format, such as M01 or M12.");
                continue;
            }
            if (usedIds.contains(id.toLowerCase(Locale.ROOT)) || memberIdTaken(id)) {
                out.println("Member ID " + id + " is already used. Please try again.");
                continue;
            }
            return id;
        }
    }

    private boolean memberIdTaken(String id) {
        String needle = "(" + id.toLowerCase(Locale.ROOT) + ",";
        for (RescueTeam team : coordinator.teams()) {
            for (String member : team.getMembers()) {
                if (member.toLowerCase(Locale.ROOT).contains(needle)) {
                    return true;
                }
            }
        }
        return false;
    }

    private String memberRecord(String name, String memberId, String phone, String email, String role) {
        StringBuilder details = new StringBuilder(memberId).append(", ").append(role);
        if (!phone.isBlank()) {
            details.append(", ").append(phone);
        }
        if (!email.isBlank()) {
            details.append(", ").append(email);
        }
        return name + " (" + details + ")";
    }

    private List<String> readAnimalTypes() throws InputEnded {
        List<String> categories = new ArrayList<>();
        String[] names = {"bird", "mammal", "reptile"};
        while (true) {
            out.println("Animal types: 1. Bird  2. Mammal  3. Reptile");
            String text = readRequired("Choose an animal type (0 to finish): ");
            int choice;
            try {
                choice = Integer.parseInt(text.trim());
            } catch (NumberFormatException ex) {
                out.println("Please enter a valid number.");
                continue;
            }
            if (choice == 0) {
                if (categories.isEmpty()) {
                    out.println("Please choose at least one animal type.");
                    continue;
                }
                return categories;
            }
            if (choice < 1 || choice > names.length) {
                out.println("Enter a number from 1 to 3, or 0 to finish.");
                continue;
            }
            String category = names[choice - 1];
            if (categories.contains(category)) {
                out.println(category.toUpperCase(Locale.ROOT) + " is already added.");
                continue;
            }
            categories.add(category);
            out.println(category.toUpperCase(Locale.ROOT) + " added.");
        }
    }

    private List<String> readOptions(String title, List<String> options) throws InputEnded {
        out.println(title + ":");
        for (int index = 0; index < options.size(); index++) {
            out.println((index + 1) + ". " + options.get(index));
        }
        List<String> chosen = new ArrayList<>();
        while (true) {
            String text = readOptional("Choose a number (0 to finish): ");
            if (text.isBlank() || text.equals("0")) {
                return chosen;
            }
            int choice;
            try {
                choice = Integer.parseInt(text.trim());
            } catch (NumberFormatException ex) {
                out.println("Please enter a valid number.");
                continue;
            }
            if (choice < 1 || choice > options.size()) {
                out.println("Enter a number from 1 to " + options.size() + ", or 0 to finish.");
                continue;
            }
            String item = options.get(choice - 1);
            if (chosen.stream().anyMatch(existing -> existing.equalsIgnoreCase(item))) {
                out.println(item + " is already added.");
                continue;
            }
            chosen.add(item);
            out.println(item + " added.");
        }
    }

    private void viewTeams() {
        List<RescueTeam> teams = coordinator.teams();
        if (teams.isEmpty()) {
            out.println("No rescue teams are registered.");
        } else {
            for (int index = 0; index < teams.size(); index++) {
                if (index > 0) {
                    out.println();
                }
                printTeamSummary(teams.get(index));
            }
        }
    }

    private void printTeamSummary(RescueTeam team) {
        int active = coordinator.activeAssignments(team.getTeamId());
        TeamStatus status = team.derivedStatus(active);
        String area = team.getArea().isEmpty() ? "-" : team.getArea();
        out.println("Team " + team.getTeamId()
                + " | Status: " + status.name()
                + " | Workload: " + active + "/" + team.getMaxSimultaneousIncidents()
                + " | Animals: " + bracketList(team.getAnimalCategories())
                + " | Area: " + area);
        out.println("Skills: " + bracketList(team.getSkills()));
        out.println("Equipment: " + bracketList(team.getEquipment()));
        out.println("Members: " + team.getMembers().size());
    }

    private void viewPendingIncidents() {
        printIncidents(
                "--- PENDING INCIDENTS (highest priority first) ---",
                coordinator.pending(),
                "No incidents are pending assignment.");
    }

    private void printIncidents(String title, List<RescueIncident> incidents, String emptyMessage) {
        if (incidents.isEmpty()) {
            out.println(emptyMessage);
            return;
        }
        out.println(title);
        for (int index = 0; index < incidents.size(); index++) {
            if (index > 0) {
                out.println();
            }
            printIncident(incidents.get(index));
        }
    }

    private void assignTeam() throws InputEnded, AssignmentRejectedException, InvalidTeamException,
            MissingEquipmentException, UnavailableTeamException, FilePersistenceException {
        out.println();
        out.println("--- ASSIGN A TEAM ---");
        out.println("Type back at any prompt to cancel.");
        String incidentId = readRequired("Incident ID (for example INC-0001): ").trim().toUpperCase(Locale.ROOT);
        assignChosenTeam(incidentId);
    }

    private void updateStatus() throws InputEnded, AssignmentRejectedException, InvalidTeamException,
            MissingEquipmentException, UnavailableTeamException, FilePersistenceException {
        out.println();
        out.println("--- UPDATE AN INCIDENT STATUS ---");
        out.println("Type back at any prompt to cancel.");
        String incidentId = readRequired("Incident ID (for example INC-0001): ").trim().toUpperCase(Locale.ROOT);
        RescueIncident incident = findIncident(incidentId);
        if (incident == null) {
            out.println("No incident with ID " + incidentId + ".");
            return;
        }
        String team = incident.getAssignedTeamId().isEmpty() ? "None" : incident.getAssignedTeamId();
        out.println("Incident " + incident.getId()
                + " | Status: " + incident.getStatus().name()
                + " | Team: " + team);
        out.println("1. Assigned");
        out.println("2. In Progress");
        out.println("3. Completed");
        switch (readChoice("Choose (1-3): ", 3)) {
            case 1 -> setAssigned(incident);
            case 2 -> setInProgress(incident);
            default -> setCompleted(incident);
        }
    }

    private void setAssigned(RescueIncident incident) throws InputEnded, AssignmentRejectedException,
            InvalidTeamException, MissingEquipmentException, UnavailableTeamException, FilePersistenceException {
        if (incident.getStatus() == IncidentStatus.ASSIGNED) {
            out.println("Incident " + incident.getId() + " is already ASSIGNED.");
            return;
        }
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            out.println("Incident " + incident.getId() + " is " + incident.getStatus().name()
                    + " and cannot be assigned again.");
            return;
        }
        assignChosenTeam(incident.getId());
    }

    /**
     * Category is checked first. A team is offered only when it also has the
     * incident's skills and special requirements, and it can take the work.
     */
    private void assignChosenTeam(String incidentId) throws InputEnded, AssignmentRejectedException,
            InvalidTeamException, MissingEquipmentException, UnavailableTeamException, FilePersistenceException {
        RescueIncident incident = findIncident(incidentId);
        if (incident == null) {
            out.println("No incident with ID " + incidentId + ".");
            return;
        }
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            out.println("Incident " + incident.getId() + " is " + incident.getStatus().name()
                    + " and cannot be assigned again.");
            return;
        }
        String category = incident.getAnimal().getCategory().name();
        out.println("Animal category: " + category);
        out.println("Required skills: " + bracketList(incident.requiredSkills()));
        out.println("Special requirements: " + bracketList(incident.requiredEquipment()));
        MatchResult result = coordinator.searchTeams(incident.getId());
        if (result.getEligible().isEmpty()) {
            out.println("No suitable team is available.");
            return;
        }
        out.println("Teams that can take this incident:");
        int number = 1;
        for (TeamMatch match : result.getEligible()) {
            out.println(number + ". " + match.getTeam().getTeamId() + " - " + match.getExplanation());
            number++;
        }
        int choice = readChoice("Choose a team (1-" + result.getEligible().size() + "): ", result.getEligible().size());
        String teamId = result.getEligible().get(choice - 1).getTeam().getTeamId();
        out.println("Checking eligibility again before assignment.");
        coordinator.assignTeam(incident.getId(), teamId);
        out.println("Assigned " + incident.getId() + " to " + teamId + ". Status is now Assigned.");
    }

    private void setInProgress(RescueIncident incident) throws AssignmentRejectedException, FilePersistenceException {
        if (incident.getStatus() == IncidentStatus.IN_PROGRESS) {
            out.println("Incident " + incident.getId() + " is already IN_PROGRESS.");
            return;
        }
        coordinator.markInProgress(incident.getId());
        out.println("Incident " + incident.getId() + " is now IN_PROGRESS.");
    }

    private void setCompleted(RescueIncident incident) throws AssignmentRejectedException, FilePersistenceException {
        if (incident.getStatus() == IncidentStatus.COMPLETED) {
            out.println("Incident " + incident.getId() + " is already COMPLETED.");
            return;
        }
        coordinator.completeIncident(incident.getId());
        out.println("Incident " + incident.getId() + " is now COMPLETED. The team's capacity was released once.");
    }

    private void changeAvailability() throws InputEnded, InvalidTeamException, FilePersistenceException {
        out.println();
        out.println("--- CHANGE TEAM AVAILABILITY ---");
        out.println("Type back at any prompt to cancel.");
        String teamId = readTeamId(true);
        RescueTeam current = findTeam(teamId);
        int active = coordinator.activeAssignments(teamId);
        out.println("Team " + current.getTeamId()
                + " | Status: " + current.derivedStatus(active).name()
                + " | Workload: " + active + "/" + current.getMaxSimultaneousIncidents());
        out.println("1. Available");
        out.println("2. Unavailable");
        boolean unavailable = readChoice("Choose (1-2): ", 2) == 2;
        coordinator.setManuallyUnavailable(teamId, unavailable);
        RescueTeam team = findTeam(teamId);
        int updatedActive = coordinator.activeAssignments(teamId);
        TeamStatus status = team.derivedStatus(updatedActive);
        out.println("Team " + team.getTeamId() + " is now " + status.name() + ".");
    }

    private void processConcurrently() throws RescueSystemException {
        out.println("Searching teams for pending incidents. Scores were already stored when each incident was reported.");
        out.println("A fixed pool of 3 threads does the work. Results are sorted afterwards. Nothing is assigned.");
        List<BatchResult> results = coordinator.processPendingConcurrently();
        if (results.isEmpty()) {
            out.println("There are no pending incidents to process.");
            return;
        }
        for (BatchResult result : results) {
            RescueIncident incident = result.getIncident();
            out.println(incident.getId() + " | " + incident.getPriorityLevel().label()
                    + " | score " + incident.getPriorityScore()
                    + " | thread " + result.getThreadName());
            if (!result.isSuccess()) {
                out.println("  Failed: " + result.getFailureMessage());
                continue;
            }
            printMatch(result.getMatches());
        }
    }

    private void exportReport() throws InputEnded, FilePersistenceException {
        String path = readOptional("Report file (press enter for reports/rescue-report.txt): ");
        java.nio.file.Path reportPath = path.isBlank()
                ? java.nio.file.Path.of("reports", "rescue-report.txt")
                : java.nio.file.Path.of(path);
        coordinator.exportReport(reportPath);
        out.println("Report saved to " + reportPath.toAbsolutePath());
        out.println("Completed and pending incidents are in separate sections. Assigned and In Progress are labelled as active work.");
    }

    private void printIncident(RescueIncident incident) {
        String species = "";
        String email = "";
        String area = "";
        List<String> noteParts = new ArrayList<>();
        String storedNotes = incident.getSpecialRequirements().getNotes();
        if (!storedNotes.isBlank()) {
            for (String piece : storedNotes.split("\\. ")) {
                String token = piece.trim();
                if (token.isEmpty()) {
                    continue;
                }
                String lower = token.toLowerCase(Locale.ROOT);
                if (lower.startsWith("species:")) {
                    species = token.substring("species:".length()).trim();
                } else if (lower.startsWith("email:")) {
                    email = token.substring("email:".length()).trim();
                } else if (lower.startsWith("area:")) {
                    area = token.substring("area:".length()).trim();
                } else {
                    noteParts.add(token);
                }
            }
        }
        String animal = incident.getAnimal().getCategory().name();
        if (!species.isEmpty()) {
            animal = animal + " (" + species + ")";
        }
        String location = incident.getLocation();
        if (!area.isEmpty() && !location.toLowerCase(Locale.ROOT).contains(area.toLowerCase(Locale.ROOT))) {
            location = location + ", " + area;
        }
        String team = incident.getAssignedTeamId().isEmpty() ? "None" : incident.getAssignedTeamId();
        String phone = incident.getReporter().getContact().isEmpty() ? "-" : incident.getReporter().getContact();
        String emailText = email.isEmpty() ? "-" : email;
        String notes = noteParts.isEmpty() ? "None" : String.join(" / ", noteParts);
        out.println("Incident " + incident.getId()
                + " | " + animal
                + " | " + incident.getCondition().name()
                + " | Animals: " + incident.getAnimalCount()
                + " | Danger: " + (incident.isImmediateDanger() ? "Yes" : "No")
                + " | Priority: " + incident.getPriorityLevel().name()
                + " (" + incident.getPriorityScore() + ")"
                + " | Status: " + incident.getStatus().name()
                + " | Team: " + team);
        out.println("    Needs: " + bracketList(incident.getSpecialRequirements().getEquipment())
                + " | Skills: " + bracketList(incident.getSpecialRequirements().getSkills()));
        out.println("    Location: " + location
                + " (Risk: " + incident.getEnvironmentalRisk().name() + ")");
        out.println("    Reporter: " + incident.getReporter().getName()
                + " (Phone: " + phone + ", Email: " + emailText + ")");
        out.println("    Notes: " + notes);
    }

    private static String bracketList(java.util.Collection<?> items) {
        if (items.isEmpty()) {
            return "[]";
        }
        List<String> names = new ArrayList<>();
        for (Object item : items) {
            names.add(String.valueOf(item));
        }
        names.sort(String::compareTo);
        return "[" + String.join(", ", names) + "]";
    }

    private RescueIncident findIncident(String incidentId) {
        for (RescueIncident incident : coordinator.incidents()) {
            if (incident.getId().equalsIgnoreCase(incidentId)) {
                return incident;
            }
        }
        return null;
    }

    private void printMatch(MatchResult result) {
        if (result.getEligible().isEmpty()) {
            out.println("  Suitable teams: none.");
        } else {
            out.println("  Suitable teams, most spare capacity first:");
            int number = 1;
            for (TeamMatch match : result.getEligible()) {
                out.println("  " + number + ". " + match.getTeam().getTeamId() + " - " + match.getExplanation());
                number++;
            }
        }
        if (!result.getExclusions().isEmpty()) {
            out.println("  Not suitable:");
            for (String exclusion : result.getExclusions()) {
                out.println("  - " + exclusion);
            }
        }
    }

    private RescueTeam findTeam(String teamId) {
        for (RescueTeam team : coordinator.teams()) {
            if (team.getTeamId().equalsIgnoreCase(teamId.trim())) {
                return team;
            }
        }
        return null;
    }

    private String readValid(String prompt, CheckedParser parser) throws InputEnded {
        while (true) {
            String text = readRequired(prompt);
            try {
                return parser.parse(text);
            } catch (RescueSystemException ex) {
                out.println(ex.getMessage());
            }
        }
    }

    private int readBoundedInt(String prompt, int minimum, int maximum, String rangeMessage) throws InputEnded {
        while (true) {
            String text = readRequired(prompt);
            try {
                int count = Integer.parseInt(text.trim());
                if (count < minimum || count > maximum) {
                    out.println(rangeMessage);
                    continue;
                }
                return count;
            } catch (NumberFormatException ex) {
                out.println("Enter a whole number, for example 2.");
            }
        }
    }

    private int readChoice(String prompt, int maximum) throws InputEnded {
        while (true) {
            String text = readRequired(prompt);
            try {
                int choice = Integer.parseInt(text.trim());
                if (choice >= 1 && choice <= maximum) {
                    return choice;
                }
            } catch (NumberFormatException ex) {
                // Ask again with the range message below.
            }
            out.println("Enter a number from 1 to " + maximum + ".");
        }
    }

    private String readPhone() throws InputEnded {
        while (true) {
            String phone = readOptional("Phone number (press Enter to skip): ");
            if (phone.isBlank()) {
                return "";
            }
            try {
                return Reporter.requireContact(phone);
            } catch (InvalidReportException ex) {
                out.println(ex.getMessage());
            }
        }
    }

    private String readEmail() throws InputEnded {
        while (true) {
            String email = readOptional("Email (press Enter to skip): ");
            if (email.isBlank()) {
                return "";
            }
            if (email.length() <= 80 && email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
                return email;
            }
            out.println("Enter an email address, or press Enter to skip.");
        }
    }

    private String specialRequirementsText(
            List<String> skills,
            List<String> equipment,
            String species,
            String email,
            String areaNote
    ) {
        List<String> parts = new ArrayList<>();
        for (String skill : skills) {
            parts.add("skill: " + skill);
        }
        for (String item : equipment) {
            parts.add("equipment: " + item);
        }
        List<String> notes = new ArrayList<>();
        if (!species.isBlank()) {
            notes.add("species: " + species.trim());
        }
        if (!email.isBlank()) {
            notes.add("email: " + email.trim());
        }
        if (!areaNote.isBlank()) {
            notes.add("area: " + areaNote.trim());
        }
        if (!notes.isEmpty()) {
            parts.add("note: " + String.join(". ", notes));
        }
        return String.join(", ", parts);
    }

    private boolean readYesNo(String prompt) throws InputEnded {
        while (true) {
            String value = readRequired(prompt).toLowerCase(Locale.ROOT);
            if (value.equals("yes") || value.equals("y")) {
                return true;
            }
            if (value.equals("no") || value.equals("n")) {
                return false;
            }
            out.println("Enter yes or no.");
        }
    }

    private String readSpecies() throws InputEnded {
        while (true) {
            String species = readRequired("Species: ").replaceAll("\\s+", " ");
            if (species.length() >= 2 && species.length() <= 60 && species.matches("[\\p{L}][\\p{L} .'-]*")) {
                return species;
            }
            out.println("Species must be letters only, for example Little egret.");
        }
    }

    private String readRequired(String prompt) throws InputEnded {
        while (true) {
            String value = readLine(prompt);
            if (!value.isBlank()) {
                return value.trim();
            }
            out.println("This value is required. Type back to cancel.");
        }
    }

    private String readOptional(String prompt) throws InputEnded {
        String value = readLine(prompt);
        return value.trim();
    }

    private String readLine(String prompt) throws InputEnded {
        out.print(prompt);
        out.flush();
        if (!scanner.hasNextLine()) {
            throw new InputEnded(true);
        }
        String value = scanner.nextLine();
        if (value.trim().equalsIgnoreCase("back")) {
            throw new InputEnded(false);
        }
        return value;
    }

    @FunctionalInterface
    private interface CheckedParser {
        String parse(String text) throws RescueSystemException;
    }

    private static final class InputEnded extends Exception {
        private final boolean leaveApplication;

        private InputEnded(boolean leaveApplication) {
            this.leaveApplication = leaveApplication;
        }
    }

    private enum Role {
        REPORTER,
        COORDINATOR,
        RESCUE_TEAM
    }
}
