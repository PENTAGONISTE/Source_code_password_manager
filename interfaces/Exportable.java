package com.passwordmanager.interfaces;

/**
 * Interface defining export behavior for vault data.
 * Classes implementing this can be serialized to a portable format.
 */
public interface Exportable {

    /**
     * Exports the object to a CSV-compatible string format.
     * @return a formatted string representing the object's data
     */
    String exportToCsv();

    /**
     * Exports the object to a plain text format.
     * @return a human-readable string representation
     */
    String exportToText();
}
