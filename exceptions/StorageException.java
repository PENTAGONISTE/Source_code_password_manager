package com.passwordmanager.exceptions;

/**
 * Thrown when a file read or write operation fails.
 * Wraps low-level IO exceptions with a user-friendly message.
 */
public class StorageException extends Exception {

    private final String filePath;

    public StorageException(String message, String filePath, Throwable cause) {
        super(message + " [file: " + filePath + "]", cause);
        this.filePath = filePath;
    }

    public String getFilePath() { return filePath; }
}
