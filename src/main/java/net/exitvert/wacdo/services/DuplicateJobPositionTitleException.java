package net.exitvert.wacdo.services;

/**
 * Raised when a job position title is already taken by another job position.
 */
public class DuplicateJobPositionTitleException extends RuntimeException {

    /**
     * @param title the title that is already taken
     *
     */
    public DuplicateJobPositionTitleException(String title) {
        super("Une fonction porte déjà l’intitulé « " + title + " ».");
    }
}
