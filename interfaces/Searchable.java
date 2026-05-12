package com.passwordmanager.interfaces;

import com.passwordmanager.model.entries.PasswordEntry;
import java.util.List;

/**
 * Interface defining search behavior across vault entries.
 * Implementing classes must provide a way to query stored entries.
 */
public interface Searchable {

    /**
     * Searches entries by a given keyword (title, username, url, tags...).
     * @param query the search keyword
     * @return a list of matching PasswordEntry objects
     */
    List<PasswordEntry> search(String query);
}
