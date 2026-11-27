package net.exitvert.wacdo.services;

/**
 * Raised when a collaborator is looked for and does not exist, or has left the company.
 *
 * <p>It is a business failure, not an HTTP concern: the service raises it, and the controller
 * decides what an HTTP client should receive.
 */
public class EmployeeNotFoundException extends RuntimeException {

    private final Long id;

    /**
     * @param id the identifier of the collaborator that could not be found
     */
    public EmployeeNotFoundException(Long id) {
        super("Aucun collaborateur ne porte l'identifiant " + id);
        this.id = id;
    }

    /**
     * The identifier of the collaborator that could not be found.
     *
     * @return the identifier of the collaborator that could not be found
     */
    public Long getId() {
        return id;
    }
}
