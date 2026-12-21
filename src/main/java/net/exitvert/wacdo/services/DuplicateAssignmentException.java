package net.exitvert.wacdo.services;

/**
 * Raised when an assignment overlaps another one in the same restaurant.
 */
public class DuplicateAssignmentException extends RuntimeException {

    /**
     * Builds the exception of a collaborator who already holds an assignment on that period.
     *
     * @param employeeName   the name of the collaborator
     * @param restaurantName the name of the restaurant
     */
    public DuplicateAssignmentException(String employeeName, String restaurantName) {
        super("Le collaborateur « " + employeeName + " » a déjà une affectation dans le restaurant « "
                + restaurantName + " » sur cette période.");
    }
}
