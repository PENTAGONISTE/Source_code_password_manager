package com.passwordmanager.utils;

import com.passwordmanager.exceptions.WeakPasswordException;
import java.security.SecureRandom;

/**
 * Utility class for password generation and strength validation.
 *
 * Provides:
 *  - Random strong password generation using SecureRandom
 *  - Password strength validation with detailed feedback
 *  - String manipulation helpers (truncation, padding, formatting)
 */
public class PasswordUtils {

    // Prevent instantiation
    private PasswordUtils() {}

    // ── Character sets for password generation ────────────────────────────────

    private static final String LOWERCASE = "abcdefghijklmnopqrstuvwxyz";
    private static final String UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String DIGITS    = "0123456789";
    private static final String SPECIAL   = "!@#$%^&*()_+-=[]{}|;:,.?";
    private static final String ALL_CHARS = LOWERCASE + UPPERCASE + DIGITS + SPECIAL;

    private static final SecureRandom RANDOM = new SecureRandom();

    // ── Generation ────────────────────────────────────────────────────────────

    /**
     * Generates a cryptographically random password of the given length.
     *
     * Guarantees at least one character from each character class
     * (uppercase, lowercase, digit, special) for strength compliance.
     *
     * @param length the desired password length (minimum 8)
     * @return a randomly generated password string
     * @throws IllegalArgumentException if length < 8
     */
    public static String generate(int length) {
        if (length < 8) throw new IllegalArgumentException("Password length must be at least 8.");

        StringBuilder sb = new StringBuilder(length);
        // Guarantee at least one from each class
        sb.append(LOWERCASE.charAt(RANDOM.nextInt(LOWERCASE.length())));
        sb.append(UPPERCASE.charAt(RANDOM.nextInt(UPPERCASE.length())));
        sb.append(DIGITS.charAt(RANDOM.nextInt(DIGITS.length())));
        sb.append(SPECIAL.charAt(RANDOM.nextInt(SPECIAL.length())));

        // Fill the rest randomly
        for (int i = 4; i < length; i++) {
            sb.append(ALL_CHARS.charAt(RANDOM.nextInt(ALL_CHARS.length())));
        }

        // Shuffle to avoid predictable pattern at start
        return shuffle(sb.toString());
    }

    /**
     * Shuffles a string using Fisher-Yates algorithm.
     */
    private static String shuffle(String input) {
        char[] chars = input.toCharArray();
        for (int i = chars.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
        return new String(chars);
    }

    // ── Validation ────────────────────────────────────────────────────────────

    /**
     * Validates that a password meets minimum strength requirements.
     *
     * Requirements:
     *   - At least 8 characters
     *   - At least one uppercase letter
     *   - At least one digit
     *   - At least one special character
     *
     * @param password the password to validate
     * @throws WeakPasswordException if the password fails any requirement,
     *                               with a descriptive message explaining what's missing
     */
    public static void validate(String password) throws WeakPasswordException {
        if (password == null || password.length() < 8) {
            throw new WeakPasswordException(
                "Password too short. Minimum 8 characters required.", password);
        }

        boolean hasUpper   = password.chars().anyMatch(Character::isUpperCase);
        boolean hasDigit   = password.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = password.chars().anyMatch(c -> SPECIAL.indexOf(c) >= 0);

        if (!hasUpper) {
            throw new WeakPasswordException(
                "Password must contain at least one uppercase letter.", password);
        }
        if (!hasDigit) {
            throw new WeakPasswordException(
                "Password must contain at least one digit (0-9).", password);
        }
        if (!hasSpecial) {
            throw new WeakPasswordException(
                "Password must contain at least one special character (!@#$%...). ", password);
        }
    }

    // ── String helpers ────────────────────────────────────────────────────────

    /**
     * Left-pads a string with spaces to a given width (for console table alignment).
     */
    public static String padRight(String s, int width) {
        if (s == null) s = "";
        if (s.length() >= width) return s.substring(0, width);
        return s + " ".repeat(width - s.length());
    }

    /**
     * Returns a visual strength bar using block characters.
     * Example: "STRONG" → "████░░"
     *
     * @param strength one of: WEAK, MEDIUM, STRONG, VERY STRONG
     * @return a formatted string bar + label
     */
    public static String strengthBar(String strength) {
        return switch (strength) {
            case "WEAK"        -> "██░░░░ WEAK";
            case "MEDIUM"      -> "████░░ MEDIUM";
            case "STRONG"      -> "█████░ STRONG";
            case "VERY STRONG" -> "██████ VERY STRONG";
            default            -> "░░░░░░ UNKNOWN";
        };
    }

    /**
     * Checks if a string is null or blank (whitespace-only).
     */
    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /**
     * Normalizes a string: trims whitespace and converts to lowercase.
     */
    public static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase();
    }
}
