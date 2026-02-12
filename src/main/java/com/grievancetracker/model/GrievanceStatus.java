package com.grievancetracker.model;

/**
 * JAVA CONCEPT: Enum (Enumeration)
 *
 * An enum is a special class that represents a fixed set of constants.
 * Think of it like a dropdown menu — the user can ONLY pick from these options.
 *
 * WHY use an enum instead of plain Strings like "Open" or "Closed"?
 *   1. Type safety — The compiler catches typos. "Opne" would be a compile error.
 *   2. Autocomplete — Your IDE suggests valid options.
 *   3. Switch-friendly — Java's switch statement works naturally with enums.
 *
 * In JavaScript you might use: const STATUS = { OPEN: 'Open', CLOSED: 'Closed' }
 * Java enums are the same idea but enforced by the compiler.
 */
public enum GrievanceStatus {
    OPEN("Open"),
    PENDING("Pending"),
    ESCALATED("Escalated"),
    CLOSED("Closed");

    // Each enum constant can hold data — here, a display-friendly label
    private final String displayName;

    // Enum constructor — always private (enums can't be instantiated with 'new')
    GrievanceStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Converts a string like "open" or "OPEN" to the matching enum constant.
     * Returns null if no match is found.
     */
    public static GrievanceStatus fromString(String text) {
        for (GrievanceStatus status : GrievanceStatus.values()) {
            if (status.displayName.equalsIgnoreCase(text) || status.name().equalsIgnoreCase(text)) {
                return status;
            }
        }
        return null;
    }
}
