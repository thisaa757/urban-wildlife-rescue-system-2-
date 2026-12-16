package cm2601.model;

import cm2601.exception.InvalidReportException;
import cm2601.exception.InvalidTeamException;

/** One piece of named equipment. Equality uses the normalised name. */
public final class Equipment {

    private final String name;

    private Equipment(String name) {
        this.name = name;
    }

    public static Equipment parseForTeam(String raw) throws InvalidTeamException {
        try {
            return parse(raw);
        } catch (InvalidReportException ex) {
            throw new InvalidTeamException(ex.getMessage());
        }
    }

    public static Equipment parseForIncident(String raw) throws InvalidReportException {
        return parse(raw);
    }

    private static Equipment parse(String raw) throws InvalidReportException {
        String name = TextTokens.normalize(raw);
        if (name.isEmpty()) {
            throw new InvalidReportException("An equipment name cannot be blank.");
        }
        if (name.length() > 40 || name.indexOf('|') >= 0 || name.indexOf('\n') >= 0 || name.indexOf(',') >= 0) {
            throw new InvalidReportException(
                    "Equipment '" + raw.trim() + "' must be 1 to 40 characters and cannot contain commas or |.");
        }
        return new Equipment(name);
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Equipment equipment)) {
            return false;
        }
        return name.equals(equipment.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }

    public static int compareNames(Equipment left, Equipment right) {
        return left.name.compareTo(right.name);
    }
}
