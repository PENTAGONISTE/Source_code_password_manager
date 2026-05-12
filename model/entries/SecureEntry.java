package com.passwordmanager.model.entries;

import com.passwordmanager.model.Category;
import com.passwordmanager.utils.EncryptionUtils;

import java.time.LocalDateTime;

/**
 * A secure entry with extra fields: TOTP key and personal notes.
 *
 * Use this for accounts that have two-factor authentication (2FA) enabled.
 * Both the password and the TOTP key are stored encrypted.
 */
public class SecureEntry extends PasswordEntry {

    /** The encrypted password. */
    private String encryptedPassword;

    /** The encrypted TOTP secret key (base32 string used by authenticator apps). */
    private String encryptedTotpKey;

    /** Additional notes about this entry (e.g., security questions, backup codes). */
    private String notes;

    /** Website URL. */
    private String url;

    // ── Constructors ──────────────────────────────────────────────────────────

    /**
     * Creates a new SecureEntry. Password and TOTP key are encrypted immediately.
     *
     * @param title      entry title
     * @param username   username/email
     * @param password   plain-text password
     * @param totpKey    plain-text TOTP secret (can be empty string if no 2FA)
     * @param notes      optional notes
     * @param url        website URL
     * @param category   category
     * @param masterKey  master key for encryption
     */
    public SecureEntry(String title, String username, String password, String totpKey,
                       String notes, String url, Category category, String masterKey) {
        super(title, username, category);
        this.encryptedPassword = EncryptionUtils.encrypt(password, masterKey);
        this.encryptedTotpKey  = EncryptionUtils.encrypt(totpKey.isEmpty() ? "NONE" : totpKey, masterKey);
        this.notes    = notes;
        this.url      = url;
    }

    /**
     * Constructor for loading from storage (secrets already encrypted).
     */
    public SecureEntry(String id, String title, String username, String encryptedPassword,
                       String encryptedTotpKey, String notes, String url,
                       Category category, LocalDateTime createdAt, LocalDateTime updatedAt) {
        super(id, title, username, category, createdAt, updatedAt);
        this.encryptedPassword = encryptedPassword;
        this.encryptedTotpKey  = encryptedTotpKey;
        this.notes  = notes;
        this.url    = url;
    }

    // ── Overrides ─────────────────────────────────────────────────────────────

    @Override
    public String getType() { return "SECURE"; }

    @Override
    public String encrypt() { return encryptedPassword; }

    @Override
    public String decrypt(String masterKey) {
        return EncryptionUtils.decrypt(encryptedPassword, masterKey);
    }

    /**
     * Decrypts the TOTP key.
     * @param masterKey the master key
     * @return plain-text TOTP secret, or "NONE" if not set
     */
    public String decryptTotpKey(String masterKey) {
        return EncryptionUtils.decrypt(encryptedTotpKey, masterKey);
    }

    @Override
    public String getDetails() {
        String decryptedTotp = encryptedTotpKey;
        boolean hasTOTP = !decryptedTotp.equals("NONE");
        String strength = evaluateStrength(encryptedPassword);

        return String.format(
            "┌─────────────────────────────────────────┐\n" +
            "│  [SECURE ENTRY] ID: %-20s│\n" +
            "├─────────────────────────────────────────┤\n" +
            "│  Title    : %-28s │\n" +
            "│  Username : %-28s │\n" +
            "│  URL      : %-28s │\n" +
            "│  Category : %-28s │\n" +
            "│  Password : %-28s │\n" +
            "│  2FA/TOTP : %-28s │\n" +
            "│  Notes    : %-28s │\n" +
            "│  Created  : %-28s │\n" +
            "│  Updated  : %-28s │\n" +
            "└─────────────────────────────────────────┘",
            id, title, username, url, category,
            "********  [Strength: " + strength + "]",
            hasTOTP ? "Configured ✓" : "Not set",
            notes.isEmpty() ? "(none)" : truncate(notes, 28),
            formatDate(createdAt), formatDate(updatedAt)
        );
    }

    @Override
    public String serialize() {
        // Escape pipe characters in notes to avoid breaking the format
        String safeNotes = notes.replace("|", "{{PIPE}}");
        return String.join("|",
            "SECURE", id, title, username, encryptedPassword,
            encryptedTotpKey, safeNotes, url, category.name(),
            createdAt.toString(), updatedAt.toString()
        );
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String truncate(String s, int maxLen) {
        return s.length() > maxLen ? s.substring(0, maxLen - 3) + "..." : s;
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getUrl()   { return url; }
    public String getNotes() { return notes; }
    public String getEncryptedPassword() { return encryptedPassword; }
    public String getEncryptedTotpKey()  { return encryptedTotpKey; }

    public void setUrl(String url)     { this.url = url; this.updatedAt = LocalDateTime.now(); }
    public void setNotes(String notes) { this.notes = notes; this.updatedAt = LocalDateTime.now(); }

    public void updatePassword(String newPassword, String masterKey) {
        this.encryptedPassword = EncryptionUtils.encrypt(newPassword, masterKey);
        this.updatedAt = LocalDateTime.now();
    }

    public void updateTotpKey(String newTotpKey, String masterKey) {
        this.encryptedTotpKey = EncryptionUtils.encrypt(newTotpKey, masterKey);
        this.updatedAt = LocalDateTime.now();
    }
}
