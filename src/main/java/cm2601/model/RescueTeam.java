package cm2601.model;

import cm2601.exception.InvalidAnimalTypeException;
import cm2601.exception.InvalidTeamException;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A rescue team. Status is not stored: {@link #derivedStatus(int)} combines the manual
 * unavailable flag with the number of active incidents.
 */
public final class RescueTeam {

    private final String teamId;
    private final List<String> members;
    private final Set<AnimalCategory> animalCategories;
    private final Set<Skill> skills;
    private final Set<Equipment> equipment;
    private final int maxSimultaneousIncidents;
    private boolean manuallyUnavailable;
    private final String area;

    private RescueTeam(
            String teamId,
            List<String> members,
            Set<AnimalCategory> animalCategories,
            Set<Skill> skills,
            Set<Equipment> equipment,
            int maxSimultaneousIncidents,
            boolean manuallyUnavailable,
            String area
    ) {
        this.teamId = teamId;
        this.members = List.copyOf(members);
        this.animalCategories = Collections.unmodifiableSet(new LinkedHashSet<>(animalCategories));
        this.skills = Collections.unmodifiableSet(new LinkedHashSet<>(skills));
        this.equipment = Collections.unmodifiableSet(new LinkedHashSet<>(equipment));
        this.maxSimultaneousIncidents = maxSimultaneousIncidents;
        this.manuallyUnavailable = manuallyUnavailable;
        this.area = area;
    }

    public static RescueTeam create(
            String teamId,
            Collection<String> members,
            Collection<String> categoryText,
            Collection<String> skillText,
            Collection<String> equipmentText,
            int maxSimultaneousIncidents,
            boolean manuallyUnavailable,
            String area
    ) throws InvalidTeamException {
        String id = requireTeamId(teamId);
        List<String> cleanMembers = requireMembers(members);
        Set<AnimalCategory> categories = requireCategories(categoryText);
        Set<Skill> cleanSkills = new LinkedHashSet<>();
        if (skillText != null) {
            for (String skill : skillText) {
                if (!cleanSkills.add(Skill.parseForTeam(skill))) {
                    throw new InvalidTeamException("Skill '" + skill.trim() + "' is repeated on team " + id + ".");
                }
            }
        }
        Set<Equipment> cleanEquipment = new LinkedHashSet<>();
        if (equipmentText != null) {
            for (String item : equipmentText) {
                if (!cleanEquipment.add(Equipment.parseForTeam(item))) {
                    throw new InvalidTeamException("Equipment '" + item.trim() + "' is repeated on team " + id + ".");
                }
            }
        }
        if (maxSimultaneousIncidents < 1) {
            throw new InvalidTeamException(
                    "Maximum simultaneous incidents for " + id + " must be at least 1.");
        }
        if (maxSimultaneousIncidents > 20) {
            throw new InvalidTeamException(
                    "Maximum simultaneous incidents for " + id + " cannot be more than 20.");
        }
        String cleanArea = area == null ? "" : area.trim().replaceAll("\\s+", " ");
        if (cleanArea.length() > 40 || cleanArea.indexOf('|') >= 0 || cleanArea.indexOf('\n') >= 0) {
            throw new InvalidTeamException("Area for " + id + " must be at most 40 characters and cannot contain |.");
        }
        return new RescueTeam(id, cleanMembers, categories, cleanSkills, cleanEquipment,
                maxSimultaneousIncidents, manuallyUnavailable, cleanArea);
    }

    public RescueTeam copy() {
        return new RescueTeam(teamId, members, animalCategories, skills, equipment,
                maxSimultaneousIncidents, manuallyUnavailable, area);
    }

    /**
     * Available means the team is not manually blocked and has no active incident.
     * Assigned means it has spare or full workload but is not blocked.
     * A manually unavailable team stays Unavailable after its work is completed.
     */
    public TeamStatus derivedStatus(int activeAssignments) {
        if (activeAssignments < 0) {
            throw new IllegalArgumentException("Active assignments cannot be negative.");
        }
        if (manuallyUnavailable) {
            return TeamStatus.UNAVAILABLE;
        }
        if (activeAssignments > 0) {
            return TeamStatus.ASSIGNED;
        }
        return TeamStatus.AVAILABLE;
    }

    public boolean supports(AnimalCategory category) {
        return animalCategories.contains(category);
    }

    public void setManuallyUnavailable(boolean manuallyUnavailable) {
        this.manuallyUnavailable = manuallyUnavailable;
    }

    private static String requireTeamId(String teamId) throws InvalidTeamException {
        if (teamId == null || teamId.isBlank()) {
            throw new InvalidTeamException("Team ID is required.");
        }
        String id = teamId.trim();
        if (!id.matches("[A-Za-z][A-Za-z0-9\\-]{0,19}")) {
            throw new InvalidTeamException(
                    "Team ID '" + id + "' must start with a letter and use only letters, digits, and hyphens (max 20).");
        }
        return id;
    }

    private static List<String> requireMembers(Collection<String> members) throws InvalidTeamException {
        if (members == null || members.isEmpty()) {
            throw new InvalidTeamException("A team needs at least one member.");
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String member : members) {
            if (member == null || member.isBlank()) {
                throw new InvalidTeamException("A team member name cannot be blank.");
            }
            String cleaned = member.trim().replaceAll("\\s+", " ");
            if (cleaned.length() < 2 || cleaned.length() > 120 || cleaned.indexOf('|') >= 0 || cleaned.indexOf('\n') >= 0) {
                throw new InvalidTeamException(
                        "Member name '" + cleaned + "' must be 2 to 120 characters and cannot contain |.");
            }
            unique.add(cleaned);
        }
        return List.copyOf(unique);
    }

    private static Set<AnimalCategory> requireCategories(Collection<String> categoryText) throws InvalidTeamException {
        if (categoryText == null || categoryText.isEmpty()) {
            throw new InvalidTeamException("A team must support at least one animal category.");
        }
        LinkedHashSet<AnimalCategory> categories = new LinkedHashSet<>();
        for (String text : categoryText) {
            try {
                if (!categories.add(AnimalCategory.parse(text))) {
                    throw new InvalidTeamException("Animal category '" + text.trim() + "' is repeated.");
                }
            } catch (InvalidAnimalTypeException ex) {
                throw new InvalidTeamException(ex.getMessage());
            }
        }
        return categories;
    }

    public String getTeamId() {
        return teamId;
    }

    public List<String> getMembers() {
        return members;
    }

    public Set<AnimalCategory> getAnimalCategories() {
        return animalCategories;
    }

    public Set<Skill> getSkills() {
        return skills;
    }

    public Set<Equipment> getEquipment() {
        return equipment;
    }

    public int getMaxSimultaneousIncidents() {
        return maxSimultaneousIncidents;
    }

    public boolean isManuallyUnavailable() {
        return manuallyUnavailable;
    }

    public String getArea() {
        return area;
    }
}
