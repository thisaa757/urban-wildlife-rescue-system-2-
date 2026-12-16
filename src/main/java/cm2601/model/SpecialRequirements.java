package cm2601.model;

import cm2601.exception.InvalidReportException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Turns the special-requirements text into skills, equipment, and a note.
 *
 * <p>Design assumption, not a rule from the brief. The brief gives examples such as
 * "climbing equipment" but does not define how free text maps to matching fields.
 *
 * <ol>
 *   <li>Text after {@code note:} is a note only. Commas inside the note are kept.</li>
 *   <li>Other comma-separated pieces may start with {@code skill:} or {@code equipment:}.</li>
 *   <li>A piece without a label is compared with the example vocabulary below.
 *       A known equipment name becomes equipment. A known skill name becomes a skill.
 *       Anything else stays a note and does not block team matching.</li>
 * </ol>
 *
 * Custom names are allowed when they use a label, for example {@code skill: abseiling}.
 * Names are normalised, so capitalisation and extra spaces do not change matching.
 */
public final class SpecialRequirements {

    public static final List<String> EXAMPLE_SKILLS = List.of(
            "bird handling",
            "mammal handling",
            "reptile handling",
            "venom safety",
            "climbing",
            "rope rescue",
            "fire safety",
            "animal transport",
            "net capture",
            "first aid",
            "water rescue",
            "tranquilizer use",
            "capture and restraint"
    );

    public static final List<String> EXAMPLE_EQUIPMENT = List.of(
            "ladder",
            "ropes",
            "fire extinguisher",
            "animal carrier",
            "net",
            "protective gloves",
            "first aid box",
            "boat",
            "snake hook",
            "tranquilizer darts",
            "transport crate",
            "torch",
            "climbing equipment",
            "first aid kit"
    );

    private final String rawText;
    private final Set<Skill> skills;
    private final Set<Equipment> equipment;
    private final String notes;

    private SpecialRequirements(String rawText, Set<Skill> skills, Set<Equipment> equipment, String notes) {
        this.rawText = rawText;
        this.skills = skills;
        this.equipment = equipment;
        this.notes = notes;
    }

    public static SpecialRequirements parse(String text) throws InvalidReportException {
        String raw = text == null ? "" : text.trim();
        if (raw.indexOf('\r') >= 0) {
            raw = raw.replace("\r\n", "\n").replace('\r', '\n');
        }
        String note = "";
        String head = raw;
        int noteAt = indexOfLabel(raw, "note:");
        if (noteAt >= 0) {
            note = raw.substring(noteAt + "note:".length()).trim();
            head = raw.substring(0, noteAt).trim();
            if (head.endsWith(",")) {
                head = head.substring(0, head.length() - 1).trim();
            }
        }
        LinkedHashSet<Skill> skills = new LinkedHashSet<>();
        LinkedHashSet<Equipment> equipment = new LinkedHashSet<>();
        List<String> extraNotes = new ArrayList<>();
        if (!head.isEmpty()) {
            for (String piece : head.split(",")) {
                String token = piece.trim();
                if (token.isEmpty()) {
                    continue;
                }
                String lower = token.toLowerCase(Locale.ROOT);
                if (lower.startsWith("skills:") || lower.startsWith("skill:")) {
                    addNamed(skills, token.substring(token.indexOf(':') + 1),
                            "A skill: label needs a skill name.", Skill::parseForIncident);
                } else if (lower.startsWith("equipments:") || lower.startsWith("equipment:") || lower.startsWith("equip:")) {
                    addNamed(equipment, token.substring(token.indexOf(':') + 1),
                            "An equipment: label needs an equipment name.", Equipment::parseForIncident);
                } else if (EXAMPLE_EQUIPMENT.contains(TextTokens.normalize(token))) {
                    equipment.add(Equipment.parseForIncident(token));
                } else if (EXAMPLE_SKILLS.contains(TextTokens.normalize(token))) {
                    skills.add(Skill.parseForIncident(token));
                } else {
                    extraNotes.add(token);
                }
            }
        }
        if (!extraNotes.isEmpty()) {
            String extra = String.join(", ", extraNotes);
            note = note.isEmpty() ? extra : extra + ". " + note;
        }
        return new SpecialRequirements(raw, Set.copyOf(skills), Set.copyOf(equipment), note);
    }

    private static <T> void addNamed(Set<T> target, String value, String emptyMessage, NamedParser<T> parser)
            throws InvalidReportException {
        List<String> items = TextTokens.splitList(value, "\\|");
        if (items.isEmpty()) {
            throw new InvalidReportException(emptyMessage);
        }
        for (String item : items) {
            target.add(parser.parse(item));
        }
    }

    @FunctionalInterface
    private interface NamedParser<T> {
        T parse(String raw) throws InvalidReportException;
    }

    private static int indexOfLabel(String text, String label) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.indexOf(label);
    }

    public String getRawText() {
        return rawText;
    }

    public Set<Skill> getSkills() {
        return skills;
    }

    public Set<Equipment> getEquipment() {
        return equipment;
    }

    public String getNotes() {
        return notes;
    }

    public String describeSkills() {
        return skills.isEmpty() ? "(none)" : join(skills);
    }

    public String describeEquipment() {
        return equipment.isEmpty() ? "(none)" : join(equipment);
    }

    private static String join(Set<?> items) {
        List<String> names = new ArrayList<>();
        for (Object item : items) {
            names.add(item.toString());
        }
        names.sort(String::compareTo);
        return String.join(", ", names);
    }
}
