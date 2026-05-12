package com.passwordmanager.model;

import com.passwordmanager.utils.EncryptionUtils;

/**
 * Represents the owner of a vault.
 * Stores the username and hashed master key for authentication.
 */
public class User {

    private final String username;

    /**
     * The master key is stored as a SHA-256-like hash (never plain text).
     */
    private String masterKeyHash;

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Creates a new User. The master key is hashed before being stored.
     *
     * @param username  the display name of this user
     * @param masterKey the plain-text master key (will be hashed)
     */
    public User(String username, String masterKey) {
        this.username      = username;
        this.masterKeyHash = EncryptionUtils.hash(masterKey);
    }

    /**
     * Constructor for loading from storage (master key already hashed).
     */
    public User(String username, String masterKeyHash, boolean alreadyHashed) {
        this.username      = username;
        this.masterKeyHash = masterKeyHash;
    }

    // ── Authentication ────────────────────────────────────────────────────────

    /**
     * Verifies a plain-text master key against the stored hash.
     *
     * @param inputKey the key entered by the user
     * @return true if the key matches
     */
    public boolean verifyMasterKey(String inputKey) {
        return masterKeyHash.equals(EncryptionUtils.hash(inputKey));
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String getUsername()      { return username; }
    public String getMasterKeyHash() { return masterKeyHash; }

    /**
     * Serializes user data for storage.
     * Format: USERNAME|MASTER_KEY_HASH
     */
    public String serialize() {
        return username + "|" + masterKeyHash;
    }

    @Override
    public String toString() {
        return "User{username='" + username + "'}";
    }
}
