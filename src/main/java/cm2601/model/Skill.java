package cm2601.model;

import cm2601.exception.InvalidReportException;
import cm2601.exception.InvalidTeamException;

/** A rescue skill compared by its normalised name, not by the original capitalisation. */
public final class Skill {

    private final String name;

    private Skill(String name) {
        this.name = name;
    }

    public static Skill parseForTeam(String raw) throws InvalidTeamException {
        try {
            return parse(raw);
        } catch (InvalidReportException ex) {
            throw new InvalidTeamException(ex.getMessage());
        }
    }

    public static Skill parseForIncident(String raw) throws InvalidReportException {
        return parse(raw);
    }

    private static Skill parse(String raw) throws InvalidReportException {
        String name = TextTokens.normalize(raw);
        if (name.isEmpty()) {
            throw new InvalidReportException("A skill name cannot be blank.");
        }
        if (name.length() > 40 || name.indexOf('|') >= 0 || name.indexOf('\n') >= 0 || name.indexOf(',') >= 0) {
            throw new InvalidReportException(
                    "Skill '" + raw.trim() + "' must be 1 to 40 characters and cannot contain commas or |.");
        }
        return new Skill(name);
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Skill skill)) {
            return false;
        }
        return name.equals(skill.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }

    public static int compareNames(Skill left, Skill right) {
        return left.name.compareTo(right.name);
    }
}
