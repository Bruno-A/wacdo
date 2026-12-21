package net.exitvert.wacdo.services;

/**
 * Raised when a collaborator is looked for and does not exist, or has left the company.
 */
public class EmployeeNotFoundException extends RuntimeException {

    /**
     * @param id the identifier of the collaborator that could not be found
     *
     */
    public EmployeeNotFoundException(Long id) {
        super("Aucun collaborateur ne porte l’identifiant " + id);
    }
}
