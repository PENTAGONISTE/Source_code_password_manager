package com.passwordmanager.service;

import com.passwordmanager.exceptions.InvalidMasterKeyException;
import com.passwordmanager.exceptions.StorageException;
import com.passwordmanager.model.User;
import com.passwordmanager.storage.FileStorage;

/**
 * Handles user registration and authentication.
 *
 * On first launch: creates a new User with a master key.
 * On subsequent launches: verifies the entered master key against the stored hash.
 *
 * Brute-force protection: locks after MAX_ATTEMPTS failed tries.
 */
public class AuthService {

    /** Maximum number of failed login attempts before the session is aborted. */
    private static final int MAX_ATTEMPTS = 3;

    private final FileStorage storage;
    private int failedAttempts = 0;

    public AuthService(FileStorage storage) {
        this.storage = storage;
    }

    // ── Registration ──────────────────────────────────────────────────────────

    /**
     * Registers a new user with the given username and master key.
     * The master key is hashed before being stored — it is never saved in plain text.
     *
     * @param username  the desired username
     * @param masterKey the chosen master key (plain text)
     * @throws StorageException if the user file cannot be written
     */
    public User register(String username, String masterKey) throws StorageException {
        User user = new User(username, masterKey);
        storage.saveUser(user);
        return user;
    }

    // ── Authentication ────────────────────────────────────────────────────────

    /**
     * Attempts to log in with a given master key.
     * Increments the failed attempt counter on each wrong key.
     *
     * @param masterKey the plain-text master key entered by the user
     * @return the authenticated User object
     * @throws InvalidMasterKeyException if the key is wrong (includes remaining attempts)
     * @throws StorageException          if the user file cannot be read
     */
    public User login(String masterKey) throws InvalidMasterKeyException, StorageException {
        if (failedAttempts >= MAX_ATTEMPTS) {
            throw new InvalidMasterKeyException(0);
        }

        User user = storage.loadUser();
        if (user == null) {
            throw new StorageException("No user account found. Please register first.", "user.dat", null);
        }

        if (user.verifyMasterKey(masterKey)) {
            failedAttempts = 0; // Reset on success
            return user;
        }

        failedAttempts++;
        int remaining = MAX_ATTEMPTS - failedAttempts;
        throw new InvalidMasterKeyException(remaining);
    }

    /**
     * Returns true if a user account exists.
     */
    public boolean userExists() {
        return storage.userExists();
    }

    /**
     * Returns true if the account is locked due to too many failed attempts.
     */
    public boolean isLocked() {
        return failedAttempts >= MAX_ATTEMPTS;
    }
}
