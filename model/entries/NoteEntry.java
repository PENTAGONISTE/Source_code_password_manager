package com.passwordmanager.model.entries;

import com.passwordmanager.model.Category;
import com.passwordmanager.utils.EncryptionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A secure note entry: stores arbitrary encrypted text with searchable tags.
 *
 * Use this for storing sensitive text like recovery codes, PINs, secret answers,
 * API keys, or any other information that doesn't fit a traditional login form.
 */
public class NoteEntry extends PasswordEntry {

    /** The encrypted content of the note. */
    private String encryptedContent;

    /**
     * Tags for categorizing and searching this note.
     * Example: ["api-key", "github", "personal"]
     */
    private List<String> tags;

    // ── Constructors ──────────────────────────────────────────────────────────

    /**
     * Creates a new NoteEntry. Content is encrypted immediately.
     *
     * @param title     entry title (e.g., "GitHub API Key")
     * @param username  optional username/owner label
     * @param content   plain-text content to encrypt and store
     * @param tags      list of searchable tags
     * @param category  category
     * @param masterKey master key for encryption
     */
    public NoteEntry(String title, String username, String content,
                     List<String> tags, Category category, String masterKey) {
        super(title, username, category);
        this.encryptedContent = EncryptionUtils.encrypt(content, masterKey);
        this.tags = new ArrayList<>(tags);
    }

    /**
     * Constructor for loading from storage.
     */
    public NoteEntry(String id, String title, String username, String encryptedContent,
                     List<String> tags, Category category,
                     LocalDateTime createdAt, LocalDateTime updatedAt) {
        super(id, title, username, category, createdAt, updatedAt);
        this.encryptedContent = encryptedContent;
        this.tags = new ArrayList<>(tags);
    }

    // ── Overrides ─────────────────────────────────────────────────────────────

    @Override
    public String getType() { return "NOTE"; }

    @Override
    public String encrypt() { return encryptedContent; }

    @Override
    public String decrypt(String masterKey) {
        return EncryptionUtils.decrypt(encryptedContent, masterKey);
    }

    @Override
    public String getDetails() {
        String tagDisplay = tags.isEmpty() ? "(none)" : String.join(", ", tags);
        return String.format(
            "┌─────────────────────────────────────────┐\n" +
            "│  [NOTE ENTRY]   ID: %-20s│\n" +
            "├─────────────────────────────────────────┤\n" +
            "│  Title    : %-28s │\n" +
            "│  Owner    : %-28s │\n" +
            "│  Tags     : %-28s │\n" +
            "│  Category : %-28s │\n" +
            "│  Content  : %-28s │\n" +
            "│  Created  : %-28s │\n" +
            "│  Updated  : %-28s │\n" +
            "└─────────────────────────────────────────┘",
            id, title, username,
            truncate(tagDisplay, 28),
            category,
            "[ENCRYPTED — use 'view' to reveal]",
            formatDate(createdAt), formatDate(updatedAt)
        );
    }

    /**
     * Serializes to pipe-delimited format.
     * Tags are joined with commas; content is encrypted.
     * Format: NOTE|ID|TITLE|USERNAME|ENCRYPTED_CONTENT|TAGS|CATEGORY|CREATED|UPDATED
     */
    @Override
    public String serialize() {
        String tagString = String.join(",", tags);
        return String.join("|",
            "NOTE", id, title, username, encryptedContent,
            tagString, category.name(),
            createdAt.toString(), updatedAt.toString()
        );
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String truncate(String s, int maxLen) {
        return s.length() > maxLen ? s.substring(0, maxLen - 3) + "..." : s;
    }

    /**
     * Returns true if any of the entry's tags match the given keyword (case-insensitive).
     */
    public boolean hasTag(String keyword) {
        return tags.stream().anyMatch(t -> t.equalsIgnoreCase(keyword));
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public List<String> getTags() { return new ArrayList<>(tags); }
    public String getEncryptedContent() { return encryptedContent; }

    public void setTags(List<String> tags) {
        this.tags = new ArrayList<>(tags);
        this.updatedAt = LocalDateTime.now();
    }

    public void addTag(String tag) {
        if (!tags.contains(tag.toLowerCase())) {
            tags.add(tag.toLowerCase());
            this.updatedAt = LocalDateTime.now();
        }
    }

    public void updateContent(String newContent, String masterKey) {
        this.encryptedContent = EncryptionUtils.encrypt(newContent, masterKey);
        this.updatedAt = LocalDateTime.now();
    }
}
