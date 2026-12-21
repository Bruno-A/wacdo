package net.exitvert.wacdo.services;

/**
 * Raised when an assignment is created without a start date.
 */
public class MissingStartDateException extends RuntimeException {

    /**
     * Builds the exception of an assignment that has no start date.
     */
    public MissingStartDateException() {
        super("La date de début est obligatoire.");
    }
}
