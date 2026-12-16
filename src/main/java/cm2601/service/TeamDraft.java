package cm2601.service;

import java.util.List;

/** The fields collected when a coordinator registers a team. */
public final class TeamDraft {

    private final String teamId;
    private final List<String> members;
    private final List<String> animalCategories;
    private final List<String> skills;
    private final List<String> equipment;
    private final int maxSimultaneousIncidents;
    private final boolean manuallyUnavailable;
    private final String area;

    public TeamDraft(
            String teamId,
            List<String> members,
            List<String> animalCategories,
            List<String> skills,
            List<String> equipment,
            int maxSimultaneousIncidents,
            boolean manuallyUnavailable,
            String area
    ) {
        this.teamId = teamId;
        this.members = List.copyOf(members);
        this.animalCategories = List.copyOf(animalCategories);
        this.skills = List.copyOf(skills);
        this.equipment = List.copyOf(equipment);
        this.maxSimultaneousIncidents = maxSimultaneousIncidents;
        this.manuallyUnavailable = manuallyUnavailable;
        this.area = area;
    }

    public String getTeamId() {
        return teamId;
    }

    public List<String> getMembers() {
        return members;
    }

    public List<String> getAnimalCategories() {
        return animalCategories;
    }

    public List<String> getSkills() {
        return skills;
    }

    public List<String> getEquipment() {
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
