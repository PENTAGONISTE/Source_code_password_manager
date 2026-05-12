package com.passwordmanager.model;

/**
 * Enum representing the available categories for password entries.
 * Entries are grouped by category inside the Vault.
 */
public enum Category {
    WORK("Work"),
    PERSONAL("Personal"),
    BANKING("Banking"),
    SOCIAL("Social"),
    OTHER("Other");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }

    /**
     * Parses a category from a string, case-insensitive.
     * Returns OTHER if no match is found.
     */
    public static Category fromString(String value) {
        for (Category c : values()) {
            if (c.displayName.equalsIgnoreCase(value) || c.name().equalsIgnoreCase(value)) {
                return c;
            }
        }
        return OTHER;
    }

    @Override
    public String toString() { return displayName; }
}
