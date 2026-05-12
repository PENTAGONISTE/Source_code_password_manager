package com.passwordmanager.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Utility class providing encryption, decryption, and hashing operations.
 *
 * Encryption algorithm: XOR cipher with a key derived from the master password.
 * The result is encoded to hex for safe storage in text files.
 *
 * Hashing: SHA-256 used for storing the master key securely.
 *
 * NOTE: XOR is used here for simplicity in a console/academic project.
 * In a production system, AES-256-GCM would be the appropriate choice.
 */
public class EncryptionUtils {

    // Prevent instantiation — this is a utility class
    private EncryptionUtils() {}

    // ── Encryption / Decryption ───────────────────────────────────────────────

    /**
     * Encrypts a plain-text string using XOR with a derived key.
     * The result is returned as a hexadecimal string.
     *
     * @param plainText the text to encrypt
     * @param masterKey the master password used as the encryption key
     * @return hex-encoded encrypted string
     */
    public static String encrypt(String plainText, String masterKey) {
        if (plainText == null || plainText.isEmpty()) return "";
        byte[] textBytes = plainText.getBytes(StandardCharsets.UTF_8);
        byte[] keyBytes  = deriveKey(masterKey, textBytes.length);
        byte[] result    = new byte[textBytes.length];

        for (int i = 0; i < textBytes.length; i++) {
            result[i] = (byte) (textBytes[i] ^ keyBytes[i]);
        }
        return bytesToHex(result);
    }

    /**
     * Decrypts a hex-encoded XOR-encrypted string.
     *
     * @param hexCipher the encrypted hex string
     * @param masterKey the master password used during encryption
     * @return the original plain-text string
     */
    public static String decrypt(String hexCipher, String masterKey) {
        if (hexCipher == null || hexCipher.isEmpty()) return "";
        byte[] cipherBytes = hexToBytes(hexCipher);
        byte[] keyBytes    = deriveKey(masterKey, cipherBytes.length);
        byte[] result      = new byte[cipherBytes.length];

        for (int i = 0; i < cipherBytes.length; i++) {
            result[i] = (byte) (cipherBytes[i] ^ keyBytes[i]);
        }
        return new String(result, StandardCharsets.UTF_8);
    }

    // ── Hashing ───────────────────────────────────────────────────────────────

    /**
     * Computes a SHA-256 hash of the input string.
     * Used to store the master key without saving it in plain text.
     *
     * @param input the string to hash
     * @return hex-encoded SHA-256 hash
     */
    public static String hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is always available in Java SE — this should never happen
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }

    // ── Key derivation ────────────────────────────────────────────────────────

    /**
     * Derives a key byte array of the desired length from the master password.
     * Repeats the SHA-256 hash bytes cyclically to match the required length.
     *
     * @param masterKey     the master password
     * @param requiredLength the number of key bytes needed
     * @return a byte array of exactly requiredLength bytes
     */
    private static byte[] deriveKey(String masterKey, int requiredLength) {
        byte[] hashBytes = hexToBytes(hash(masterKey));
        byte[] keyBytes  = new byte[requiredLength];

        for (int i = 0; i < requiredLength; i++) {
            keyBytes[i] = hashBytes[i % hashBytes.length];
        }
        return keyBytes;
    }

    // ── Hex helpers ───────────────────────────────────────────────────────────

    /**
     * Converts a byte array to a lowercase hex string.
     */
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * Converts a hex string back to a byte array.
     */
    private static byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                                 + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    // ── Password masking ─────────────────────────────────────────────────────

    /**
     * Masks a password for display purposes.
     * Shows first and last characters with asterisks in between.
     * Short passwords (< 4 chars) are fully masked.
     *
     * @param password the plain-text password to mask
     * @return a masked string like "a*****z"
     */
    public static String mask(String password) {
        if (password == null || password.length() < 4) {
            return "****";
        }
        int starCount = Math.min(password.length() - 2, 6);
        return password.charAt(0) + "*".repeat(starCount) + password.charAt(password.length() - 1);
    }
}
