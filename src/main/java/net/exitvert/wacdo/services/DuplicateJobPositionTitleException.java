package net.exitvert.wacdo.services;

/**
 * Raised when a job position title is already taken by another job position.
 *
 * <p>Two titles are the same when they differ neither by their case nor by their accents: a
 * user typing "equipier polyvalent" is naming "Équipier polyvalent", and the application has
 * to tell him that the title is already taken rather than to store a second row.
 */
public class DuplicateJobPositionTitleException extends RuntimeException {

    /**
     * @param title the title that is already taken
     */
    public DuplicateJobPositionTitleException(String title) {
        super("Une fonction porte déjà l'intitulé « " + title + " ».");
    }
}
