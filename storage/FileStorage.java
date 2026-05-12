package com.passwordmanager.storage;

import com.passwordmanager.exceptions.StorageException;
import com.passwordmanager.model.Category;
import com.passwordmanager.model.User;
import com.passwordmanager.model.entries.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Handles all file I/O for persisting vault data to disk.
 *
 * File layout (in the data/ directory):
 *   data/user.dat     — stores username + hashed master key
 *   data/vault.dat    — stores all serialized password entries
 *
 * Format: one entry per line, pipe-delimited, first field is the type.
 *
 * The passwords inside the vault are already XOR-encrypted before being
 * passed to this class — FileStorage only handles reading/writing strings.
 */
public class FileStorage {

    /** Directory where data files are stored. */
    private static final String DATA_DIR  = "data";
    private static final String USER_FILE = DATA_DIR + "/user.dat";
    private static final String VAULT_FILE = DATA_DIR + "/vault.dat";

    // ── Initialization ────────────────────────────────────────────────────────

    /**
     * Ensures the data directory exists. Creates it if missing.
     *
     * @throws StorageException if the directory cannot be created
     */
    public void init() throws StorageException {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
        } catch (IOException e) {
            throw new StorageException("Cannot create data directory", DATA_DIR, e);
        }
    }

    // ── User ──────────────────────────────────────────────────────────────────

    /**
     * Saves a User object to user.dat (overwrites existing file).
     *
     * @param user the user to save
     * @throws StorageException on I/O failure
     */
    public void saveUser(User user) throws StorageException {
        writeLine(USER_FILE, user.serialize());
    }

    /**
     * Loads the User from user.dat.
     *
     * @return the stored User, or null if no user file exists
     * @throws StorageException on I/O failure or corrupt data
     */
    public User loadUser() throws StorageException {
        if (!fileExists(USER_FILE)) return null;
        String line = readFirstLine(USER_FILE);
        if (line == null || line.isEmpty()) return null;

        String[] parts = line.split("\\|", 2);
        if (parts.length < 2) {
            throw new StorageException("Corrupt user file", USER_FILE,
                new IllegalStateException("Expected 2 fields, got " + parts.length));
        }
        // Constructor with alreadyHashed=true so we don't hash again
        return new User(parts[0], parts[1], true);
    }

    /**
     * Returns true if a user account has already been set up.
     */
    public boolean userExists() {
        return fileExists(USER_FILE);
    }

    // ── Vault entries ─────────────────────────────────────────────────────────

    /**
     * Saves all vault entries to vault.dat.
     * The file is completely overwritten on each save.
     *
     * @param entries a flat list of all PasswordEntry objects
     * @throws StorageException on I/O failure
     */
    public void saveEntries(List<PasswordEntry> entries) throws StorageException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(VAULT_FILE), StandardCharsets.UTF_8))) {
            for (PasswordEntry entry : entries) {
                writer.write(entry.serialize());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new StorageException("Failed to save vault entries", VAULT_FILE, e);
        }
    }

    /**
     * Loads all vault entries from vault.dat.
     *
     * @return a list of deserialized PasswordEntry objects
     * @throws StorageException on I/O failure or corrupt data
     */
    public List<PasswordEntry> loadEntries() throws StorageException {
        List<PasswordEntry> entries = new ArrayList<>();
        if (!fileExists(VAULT_FILE)) return entries;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(VAULT_FILE), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                line = line.trim();
                if (line.isEmpty()) continue;
                try {
                    PasswordEntry entry = deserialize(line);
                    if (entry != null) entries.add(entry);
                } catch (Exception e) {
                    // Log the bad line but continue loading the rest
                    System.err.println("[WARN] Skipping corrupt entry at line " + lineNumber + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new StorageException("Failed to load vault entries", VAULT_FILE, e);
        }
        return entries;
    }

    // ── Export ────────────────────────────────────────────────────────────────

    /**
     * Exports entries to a plain-text file (passwords are NOT decrypted).
     *
     * @param entries     list of entries to export
     * @param outputPath  destination file path
     * @throws StorageException on I/O failure
     */
    public void exportToFile(List<PasswordEntry> entries, String outputPath) throws StorageException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(outputPath), StandardCharsets.UTF_8))) {
            writer.write("=== Password Manager Export ===");
            writer.newLine();
            writer.write("Exported entries: " + entries.size());
            writer.newLine();
            writer.write("=".repeat(40));
            writer.newLine();
            for (PasswordEntry entry : entries) {
                writer.write(entry.toString());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new StorageException("Failed to export entries", outputPath, e);
        }
    }

    // ── Deserialization ───────────────────────────────────────────────────────

    /**
     * Deserializes a single pipe-delimited line into the appropriate PasswordEntry subclass.
     *
     * @param line the raw line from vault.dat
     * @return a PasswordEntry instance, or null if the line is unrecognized
     */
    private PasswordEntry deserialize(String line) {
        String[] p = line.split("\\|");
        String type = p[0];

        return switch (type) {
            case "BASIC"  -> deserializeBasic(p);
            case "SECURE" -> deserializeSecure(p);
            case "NOTE"   -> deserializeNote(p);
            default -> null;
        };
    }

    /**
     * Deserializes a BASIC entry.
     * Format: BASIC|ID|TITLE|USERNAME|ENCRYPTED_PWD|URL|CATEGORY|CREATED|UPDATED
     */
    private BasicEntry deserializeBasic(String[] p) {
        return new BasicEntry(
            p[1], p[2], p[3], p[4], p[5],
            Category.fromString(p[6]),
            LocalDateTime.parse(p[7]),
            LocalDateTime.parse(p[8])
        );
    }

    /**
     * Deserializes a SECURE entry.
     * Format: SECURE|ID|TITLE|USERNAME|ENC_PWD|ENC_TOTP|NOTES|URL|CATEGORY|CREATED|UPDATED
     */
    private SecureEntry deserializeSecure(String[] p) {
        String notes = p[6].replace("{{PIPE}}", "|"); // un-escape pipe chars
        return new SecureEntry(
            p[1], p[2], p[3], p[4], p[5],
            notes, p[7],
            Category.fromString(p[8]),
            LocalDateTime.parse(p[9]),
            LocalDateTime.parse(p[10])
        );
    }

    /**
     * Deserializes a NOTE entry.
     * Format: NOTE|ID|TITLE|USERNAME|ENCRYPTED_CONTENT|TAGS|CATEGORY|CREATED|UPDATED
     */
    private NoteEntry deserializeNote(String[] p) {
        List<String> tags = new ArrayList<>();
        if (!p[5].isEmpty()) {
            tags = Arrays.asList(p[5].split(","));
        }
        return new NoteEntry(
            p[1], p[2], p[3], p[4],
            tags,
            Category.fromString(p[6]),
            LocalDateTime.parse(p[7]),
            LocalDateTime.parse(p[8])
        );
    }

    // ── I/O Helpers ───────────────────────────────────────────────────────────

    private boolean fileExists(String path) {
        return Files.exists(Paths.get(path));
    }

    private void writeLine(String filePath, String content) throws StorageException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(filePath), StandardCharsets.UTF_8))) {
            writer.write(content);
            writer.newLine();
        } catch (IOException e) {
            throw new StorageException("Failed to write file", filePath, e);
        }
    }

    private String readFirstLine(String filePath) throws StorageException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8))) {
            return reader.readLine();
        } catch (IOException e) {
            throw new StorageException("Failed to read file", filePath, e);
        }
    }
}
