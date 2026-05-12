package com.passwordmanager.exceptions;

/**
 * Thrown when an entry cannot be found by its ID or title.
 */
public class EntryNotFoundException extends Exception {

    private final String identifier;

    public EntryNotFoundException(String identifier) {
        super("No entry found with identifier: '" + identifier + "'.");
        this.identifier = identifier;
    }

    public String getIdentifier() { return identifier; }
}
