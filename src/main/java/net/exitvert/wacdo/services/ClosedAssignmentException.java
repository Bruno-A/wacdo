package net.exitvert.wacdo.services;

/**
 * Raised when an assignment that is over is edited.
 *
 * <p>An assignment whose period is over is the history of the collaborator: the history is
 * read-only, and the application refuses to change a period that already happened.
 */
public class ClosedAssignmentException extends RuntimeException {

    /**
     * Builds the exception of an assignment that is over.
     *
     * @param employeeName   the name of the collaborator
     * @param restaurantName the name of the restaurant
     */
    public ClosedAssignmentException(String employeeName, String restaurantName) {
        super("L’affectation de « " + employeeName + " » dans le restaurant « " + restaurantName
                + " » est terminée : elle n’est plus modifiable.");
    }
}
