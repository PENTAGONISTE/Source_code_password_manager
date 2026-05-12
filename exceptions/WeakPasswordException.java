package com.passwordmanager.exceptions;

/**
 * Thrown when a password does not meet the required strength criteria.
 * Strength rules: min 8 chars, at least one uppercase, one digit, one special char.
 */
public class WeakPasswordException extends Exception {

    private final String password;

    public WeakPasswordException(String message, String password) {
        super(message);
        this.password = password;
    }

    /**
     * Returns the offending password (masked) for logging purposes.
     */
    public String getMaskedPassword() {
        if (password == null || password.isEmpty()) return "";
        return "*".repeat(password.length());
    }
}
