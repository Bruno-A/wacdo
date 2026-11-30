package net.exitvert.wacdo.services;

/**
 * Raised when an assignment that is over is edited.
 *
 * <p>An assignment whose period is over is the history of the collaborator: the history is
 * read-only, and the application refuses to change a period that already happened.
 */
public class ClosedAssignmentException extends RuntimeException {

    private final String employeeName;

    private final String restaurantName;

    /**
     * Builds the exception of an assignment that is over.
     *
     * @param employeeName   the name of the collaborator
     * @param restaurantName the name of the restaurant
     */
    public ClosedAssignmentException(String employeeName, String restaurantName) {
        super("L’affectation de « " + employeeName + " » dans le restaurant « " + restaurantName
                + " » est terminée : elle n’est plus modifiable.");
        this.employeeName = employeeName;
        this.restaurantName = restaurantName;
    }

    /**
     * The name of the collaborator the assignment belongs to.
     *
     * @return the name of the collaborator
     */
    public String getEmployeeName() {
        return employeeName;
    }

    /**
     * The name of the restaurant the collaborator was assigned to.
     *
     * @return the name of the restaurant
     */
    public String getRestaurantName() {
        return restaurantName;
    }
}
