package net.exitvert.wacdo.services;

/**
 * Raised when an assignment is created without a start date.
 *
 * <p>An assignment starts on a day: a row without one would not say when the collaborator
 * joined the restaurant, and the team in post could not be sorted by its beginning.
 */
public class MissingStartDateException extends RuntimeException {

    /**
     * Builds the exception of an assignment that has no start date.
     */
    public MissingStartDateException() {
        super("La date de début est obligatoire.");
    }
}
