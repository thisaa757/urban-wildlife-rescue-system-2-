package cm2601.model;

import cm2601.exception.InvalidReportException;

/** Contact details for the person who reported the incident. */
public final class Reporter {

    private final String name;
    private final String contact;
    private final ReporterRole role;

    private Reporter(String name, String contact, ReporterRole role) {
        this.name = name;
        this.contact = contact;
        this.role = role;
    }

    public static Reporter create(String name, String contact, ReporterRole role) throws InvalidReportException {
        if (role == null) {
            throw new InvalidReportException("Reporter role is missing. Use public or staff.");
        }
        String cleanName = requireName(name);
        String cleanContact = requireContact(contact);
        return new Reporter(cleanName, cleanContact, role);
    }

    /**
     * A blank phone number is allowed. A number that is entered must contain 10 to 15 digits.
     * Spaces, hyphens, and brackets are allowed, and a leading + is allowed.
     */
    public static String requireContact(String contact) throws InvalidReportException {
        if (contact == null || contact.isBlank()) {
            return "";
        }
        String trimmed = contact.trim();
        if (trimmed.length() > 20) {
            throw new InvalidReportException("Reporter contact is too long. Enter the phone number only.");
        }
        String compact = trimmed.replaceAll("[\\-() ]", "");
        if (!compact.matches("\\+?[0-9]{10,15}")) {
            throw new InvalidReportException(
                    "Phone number '" + trimmed + "' is not valid. "
                            + "Use 10 to 15 digits, for example 0771234567 or +94 77 123 4567.");
        }
        return trimmed;
    }

    public static String requireName(String name) throws InvalidReportException {
        if (name == null || name.isBlank()) {
            throw new InvalidReportException("Reporter name is required.");
        }
        String trimmed = name.trim().replaceAll("\\s+", " ");
        if (trimmed.length() < 2 || trimmed.length() > 60 || !trimmed.matches("[\\p{L}][\\p{L} .'-]*")) {
            throw new InvalidReportException(
                    "Reporter name '" + trimmed + "' should be 2 to 60 letters, with spaces, hyphens, or apostrophes.");
        }
        return trimmed;
    }

    public String getName() {
        return name;
    }

    public String getContact() {
        return contact;
    }

    public ReporterRole getRole() {
        return role;
    }
}
