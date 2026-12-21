package net.exitvert.wacdo.services;

/**
 * Raised when a job position is looked for and does not exist.
 */
public class JobPositionNotFoundException extends RuntimeException {

    /**
     * @param id the identifier of the job position that could not be found
     *
     */
    public JobPositionNotFoundException(Long id) {
        super("Aucune fonction ne porte l’identifiant " + id);
    }
}
