package com.passwordmanager.model.entries;

import com.passwordmanager.interfaces.Encryptable;
import com.passwordmanager.model.Category;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Abstract base class for all password entry types.
 *
 * Defines the common structure shared by BasicEntry, SecureEntry, and NoteEntry.
 * Subclasses must implement Encryptable to handle their own encryption logic.
 *
 * Hierarchy:
 *   PasswordEntry (abstract)
 *   ├── BasicEntry       (website login with URL)
 *   ├── SecureEntry      (login + TOTP + notes)
 *   └── NoteEntry        (secure text note with tags)
 */
public abstract class PasswordEntry implements Encryptable {

    // ── Fields ────────────────────────────────────────────────────────────────

    /** Unique identifier generated at creation time. */
    protected final String id;

    /** Human-readable title for this entry (e.g. "Gmail", "Netflix"). */
    protected String title;

    /** The username or email associated with this entry. */
    protected String username;

    /** Category this entry belongs to (WORK, PERSONAL, etc.). */
    protected Category category;

    /** Timestamp of when the entry was created. */
    protected final LocalDateTime createdAt;

    /** Timestamp of the last modification. */
    protected LocalDateTime updatedAt;

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Creates a new PasswordEntry with a generated UUID and current timestamp.
     *
     * @param title    entry title
     * @param username associated username or email
     * @param category the category this entry belongs to
     */
    protected PasswordEntry(String title, String username, Category category) {
        this.id        = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.title     = title;
        this.username  = username;
        this.category  = category;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Constructor used when loading entries from storage (preserves original ID and timestamps).
     */
    protected PasswordEntry(String id, String title, String username,
                             Category category, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id        = id;
        this.title     = title;
        this.username  = username;
        this.category  = category;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // ── Abstract methods ──────────────────────────────────────────────────────

    /**
     * Returns the type label of this entry (e.g. "Basic", "Secure", "Note").
     * Used for display and serialization.
     */
    public abstract String getType();

    /**
     * Returns a formatted multi-line summary of all fields.
     * Passwords are masked in the output.
     */
    public abstract String getDetails();

    /**
     * Serializes this entry to a pipe-delimited string for file storage.
     * Format is defined by each subclass.
     */
    public abstract String serialize();

    // ── Password strength ─────────────────────────────────────────────────────

    /**
     * Evaluates the strength of a given password string.
     * Rules:
     *   - WEAK    : length < 8
     *   - MEDIUM  : length >= 8, has digits OR uppercase
     *   - STRONG  : length >= 12, has uppercase, digit, AND special char
     *   - VERY STRONG: length >= 16 + all criteria
     *
     * @param password the password to evaluate
     * @return a string label: "WEAK", "MEDIUM", "STRONG", "VERY STRONG"
     */
    public static String evaluateStrength(String password) {
        if (password == null || password.length() < 8) return "WEAK";

        boolean hasUpper   = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLower   = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit   = password.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = password.chars().anyMatch(c -> "!@#$%^&*()_+-=[]{}|;':\",./<>?".indexOf(c) >= 0);

        int score = 0;
        if (password.length() >= 8)  score++;
        if (password.length() >= 12) score++;
        if (password.length() >= 16) score++;
        if (hasUpper && hasLower)    score++;
        if (hasDigit)                score++;
        if (hasSpecial)              score++;

        if (score <= 2) return "WEAK";
        if (score <= 3) return "MEDIUM";
        if (score <= 4) return "STRONG";
        return "VERY STRONG";
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getId()           { return id; }
    public String getTitle()        { return title; }
    public String getUsername()     { return username; }
    public Category getCategory()   { return category; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setTitle(String title) {
        this.title = title;
        this.updatedAt = LocalDateTime.now();
    }

    public void setUsername(String username) {
        this.username = username;
        this.updatedAt = LocalDateTime.now();
    }

    public void setCategory(Category category) {
        this.category = category;
        this.updatedAt = LocalDateTime.now();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Formats a LocalDateTime to a readable string. */
    protected String formatDate(LocalDateTime dt) {
        return dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    @Override
    public String toString() {
        return String.format("[%s] %-20s | %-15s | %s", id, title, username, category);
    }
}
