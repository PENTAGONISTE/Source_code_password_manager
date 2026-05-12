package com.passwordmanager.exceptions;

/**
 * Thrown when an entry with the same title already exists in the same category.
 */
public class DuplicateEntryException extends Exception {

    private final String entryTitle;
    private final String category;

    public DuplicateEntryException(String entryTitle, String category) {
        super("An entry named '" + entryTitle + "' already exists in category [" + category + "].");
        this.entryTitle = entryTitle;
        this.category = category;
    }

    public String getEntryTitle() { return entryTitle; }
    public String getCategory()   { return category; }
}
