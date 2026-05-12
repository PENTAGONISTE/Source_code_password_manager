package com.passwordmanager.interfaces;

/**
 * Interface defining encryption behavior for sensitive entries.
 * Any entry that stores sensitive data must implement this interface.
 */
public interface Encryptable {

    /**
     * Encrypts the sensitive content of the entry.
     * @return the encrypted string representation
     */
    String encrypt();

    /**
     * Decrypts the content using the provided key.
     * @param key the master key used for decryption
     * @return the decrypted string
     */
    String decrypt(String key);
}
