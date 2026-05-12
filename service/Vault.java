package com.passwordmanager.service;

import com.passwordmanager.exceptions.*;
import com.passwordmanager.interfaces.Exportable;
import com.passwordmanager.interfaces.Searchable;
import com.passwordmanager.model.Category;
import com.passwordmanager.model.entries.*;
import com.passwordmanager.storage.FileStorage;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Core service class managing all vault operations.
 *
 * The Vault is the heart of the application. It:
 *   - Stores entries in a Map grouped by Category
 *   - Implements Searchable to query across all entries
 *   - Implements Exportable to serialize vault contents
 *   - Delegates persistence to FileStorage
 *
 * All mutating operations call save() automatically to keep the file in sync.
 */
public class Vault implements Searchable, Exportable {

    // ── State ─────────────────────────────────────────────────────────────────

    /**
     * Primary data structure: entries grouped by category.
     * Using LinkedHashMap to preserve insertion order of categories.
     */
    private final Map<Category, List<PasswordEntry>> entries = new LinkedHashMap<>();

    /** The current session's master key (kept in memory during the session only). */
    private final String masterKey;

    /** File persistence layer. */
    private final FileStorage storage;

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Creates a Vault with a given master key and storage backend.
     * Initializes empty lists for all categories.
     *
     * @param masterKey the session master key
     * @param storage   the FileStorage instance for persistence
     */
    public Vault(String masterKey, FileStorage storage) {
        this.masterKey = masterKey;
        this.storage   = storage;

        // Initialize a list for every category upfront
        for (Category cat : Category.values()) {
            entries.put(cat, new ArrayList<>());
        }
    }

    // ── Add / Remove / Update ─────────────────────────────────────────────────

    /**
     * Adds a new entry to the vault.
     *
     * @param entry the entry to add
     * @throws DuplicateEntryException if a same-titled entry exists in the same category
     * @throws StorageException        if the file cannot be updated
     */
    public void addEntry(PasswordEntry entry) throws DuplicateEntryException, StorageException {
        List<PasswordEntry> categoryList = entries.get(entry.getCategory());

        // Check for duplicates in the same category
        boolean duplicate = categoryList.stream()
            .anyMatch(e -> e.getTitle().equalsIgnoreCase(entry.getTitle()));
        if (duplicate) {
            throw new DuplicateEntryException(entry.getTitle(), entry.getCategory().getDisplayName());
        }

        categoryList.add(entry);
        save();
    }

    /**
     * Removes an entry by its ID.
     *
     * @param id the entry ID to remove
     * @throws EntryNotFoundException if no entry matches the given ID
     * @throws StorageException       on file write failure
     */
    public void removeEntry(String id) throws EntryNotFoundException, StorageException {
        for (List<PasswordEntry> list : entries.values()) {
            Optional<PasswordEntry> found = list.stream()
                .filter(e -> e.getId().equalsIgnoreCase(id))
                .findFirst();
            if (found.isPresent()) {
                list.remove(found.get());
                save();
                return;
            }
        }
        throw new EntryNotFoundException(id);
    }

    /**
     * Finds an entry by ID.
     *
     * @param id the entry ID
     * @return the matching PasswordEntry
     * @throws EntryNotFoundException if not found
     */
    public PasswordEntry findById(String id) throws EntryNotFoundException {
        return getAllEntries().stream()
            .filter(e -> e.getId().equalsIgnoreCase(id))
            .findFirst()
            .orElseThrow(() -> new EntryNotFoundException(id));
    }

    // ── Search (implements Searchable) ────────────────────────────────────────

    /**
     * Searches all entries by title, username, URL, or tags (case-insensitive).
     *
     * @param query the keyword to search for
     * @return a list of matching entries across all categories
     */
    @Override
    public List<PasswordEntry> search(String query) {
        if (query == null || query.trim().isEmpty()) return getAllEntries();
        String q = query.trim().toLowerCase();

        return getAllEntries().stream()
            .filter(e -> {
                boolean matchesBase = e.getTitle().toLowerCase().contains(q)
                    || e.getUsername().toLowerCase().contains(q)
                    || e.getCategory().getDisplayName().toLowerCase().contains(q);

                // Also search URL for BasicEntry and SecureEntry
                if (e instanceof BasicEntry be) {
                    return matchesBase || be.getUrl().toLowerCase().contains(q);
                }
                if (e instanceof SecureEntry se) {
                    return matchesBase || se.getUrl().toLowerCase().contains(q);
                }
                // Also search tags for NoteEntry
                if (e instanceof NoteEntry ne) {
                    return matchesBase || ne.hasTag(q);
                }
                return matchesBase;
            })
            .collect(Collectors.toList());
    }

    // ── Export (implements Exportable) ────────────────────────────────────────

    /**
     * Exports all entries as a CSV string.
     * Passwords are NOT included in the export for security.
     */
    @Override
    public String exportToCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("ID,Type,Title,Username,Category,Created\n");
        for (PasswordEntry e : getAllEntries()) {
            sb.append(String.join(",",
                e.getId(), e.getType(), e.getTitle(),
                e.getUsername(), e.getCategory().getDisplayName(),
                e.getCreatedAt().toString()
            )).append("\n");
        }
        return sb.toString();
    }

    /**
     * Exports all entries as a plain text summary.
     */
    @Override
    public String exportToText() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Vault Export ===\n");
        sb.append("Total entries: ").append(getTotalCount()).append("\n\n");

        for (Category cat : Category.values()) {
            List<PasswordEntry> list = entries.get(cat);
            if (!list.isEmpty()) {
                sb.append("[ ").append(cat.getDisplayName()).append(" ]\n");
                list.forEach(e -> sb.append("  ").append(e).append("\n"));
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    /**
     * Returns a flat list of all entries across all categories.
     */
    public List<PasswordEntry> getAllEntries() {
        return entries.values().stream()
            .flatMap(Collection::stream)
            .collect(Collectors.toList());
    }

    /**
     * Returns entries in a specific category.
     */
    public List<PasswordEntry> getByCategory(Category category) {
        return new ArrayList<>(entries.get(category));
    }

    /**
     * Returns the total number of entries in the vault.
     */
    public int getTotalCount() {
        return entries.values().stream().mapToInt(List::size).sum();
    }

    /**
     * Returns the current session master key.
     * Used by service classes for decryption operations.
     */
    public String getMasterKey() { return masterKey; }

    /**
     * Returns the category-grouped entry map for display.
     */
    public Map<Category, List<PasswordEntry>> getEntriesMap() {
        return Collections.unmodifiableMap(entries);
    }

    // ── Persistence ───────────────────────────────────────────────────────────

    /**
     * Loads entries from the storage backend into the vault.
     *
     * @throws StorageException on I/O failure
     */
    public void load() throws StorageException {
        List<PasswordEntry> loaded = storage.loadEntries();
        // Clear and re-populate
        entries.values().forEach(List::clear);
        for (PasswordEntry entry : loaded) {
            entries.get(entry.getCategory()).add(entry);
        }
    }

    /**
     * Persists all current vault entries to the storage backend.
     *
     * @throws StorageException on I/O failure
     */
    public void save() throws StorageException {
        storage.saveEntries(getAllEntries());
    }

    /**
     * Exports the vault to a file using the storage backend.
     *
     * @param outputPath the destination file path
     * @throws StorageException on I/O failure
     */
    public void exportToFile(String outputPath) throws StorageException {
        storage.exportToFile(getAllEntries(), outputPath);
    }
}
