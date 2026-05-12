package com.passwordmanager.exceptions;

/**
 * Thrown when the provided master key does not match the stored hash.
 * Used during vault unlock / authentication.
 */
public class InvalidMasterKeyException extends Exception {

    private final int attemptsRemaining;

    public InvalidMasterKeyException(int attemptsRemaining) {
        super("Invalid master key. Attempts remaining: " + attemptsRemaining);
        this.attemptsRemaining = attemptsRemaining;
    }

    public int getAttemptsRemaining() { return attemptsRemaining; }
}
