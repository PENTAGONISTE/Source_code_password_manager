package com.passwordmanager.model.entries;

import com.passwordmanager.model.Category;
import com.passwordmanager.utils.EncryptionUtils;

import java.time.LocalDateTime;

/**
 * A basic password entry: stores a website login with URL and password.
 *
 * This is the simplest entry type — suitable for most website accounts.
 * The password is stored encrypted via XOR cipher with the master key.
 */
public class BasicEntry extends PasswordEntry {

    /** The encrypted password (stored as hex string). */
    private String encryptedPassword;

    /** The website URL associated with this login. */
    private String url;

    // ── Constructors ──────────────────────────────────────────────────────────

    /**
     * Creates a new BasicEntry. Password is encrypted immediately on creation.
     *
     * @param title     entry title (e.g. "Gmail")
     * @param username  username or email
     * @param password  plain-text password (will be encrypted)
     * @param url       the website URL
     * @param category  category for grouping
     * @param masterKey the master key used for encryption
     */
    public BasicEntry(String title, String username, String password,
                      String url, Category category, String masterKey) {
        super(title, username, category);
        this.encryptedPassword = EncryptionUtils.encrypt(password, masterKey);
        this.url = url;
    }

    /**
     * Constructor for loading from storage (password is already encrypted).
     */
    public BasicEntry(String id, String title, String username, String encryptedPassword,
                      String url, Category category, LocalDateTime createdAt, LocalDateTime updatedAt) {
        super(id, title, username, category, createdAt, updatedAt);
        this.encryptedPassword = encryptedPassword;
        this.url = url;
    }

    // ── Overrides ─────────────────────────────────────────────────────────────

    @Override
    public String getType() { return "BASIC"; }

    @Override
    public String encrypt() { return encryptedPassword; }

    @Override
    public String decrypt(String masterKey) {
        return EncryptionUtils.decrypt(encryptedPassword, masterKey);
    }

    /**
     * Returns a formatted detail view. Password is shown decrypted only when
     * the user explicitly requests it (not here — this shows masked version).
     */
    @Override
    public String getDetails() {
        String strength = evaluateStrength(encryptedPassword);
        return String.format(
            "┌─────────────────────────────────────────┐\n" +
            "│  [BASIC ENTRY]  ID: %-20s │\n" +
            "├─────────────────────────────────────────┤\n" +
            "│  Title    : %-28s │\n" +
            "│  Username : %-28s │\n" +
            "│  URL      : %-28s │\n" +
            "│  Category : %-28s │\n" +
            "│  Password : %-28s │\n" +
            "│  Created  : %-28s │\n" +
            "│  Updated  : %-28s │\n" +
            "└─────────────────────────────────────────┘",
            id, title, username, url, category,
            "********  [Strength: " + strength + "]",
            formatDate(createdAt), formatDate(updatedAt)
        );
    }

    /**
     * Serializes to pipe-delimited format for file persistence.
     * Format: TYPE|ID|TITLE|USERNAME|ENCRYPTED_PWD|URL|CATEGORY|CREATED|UPDATED
     */
    @Override
    public String serialize() {
        return String.join("|",
            "BASIC", id, title, username, encryptedPassword,
            url, category.name(),
            createdAt.toString(), updatedAt.toString()
        );
    }

    // ── Password update ───────────────────────────────────────────────────────

    /**
     * Updates the password, re-encrypting it with the master key.
     *
     * @param newPassword plain-text new password
     * @param masterKey   the current master key
     */
    public void updatePassword(String newPassword, String masterKey) {
        this.encryptedPassword = EncryptionUtils.encrypt(newPassword, masterKey);
        this.updatedAt = LocalDateTime.now();
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; this.updatedAt = LocalDateTime.now(); }
    public String getEncryptedPassword() { return encryptedPassword; }
}
