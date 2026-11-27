package net.exitvert.wacdo.services;

/**
 * Raised when an assignment overlaps another one in the same restaurant.
 *
 * <p>A collaborator cannot be in two places at the same time in the same restaurant: a second
 * assignment on a period he already holds would put him twice in the same team, and the
 * application has to refuse it rather than to store a row nobody can read.
 *
 * <p>Two assignments whose periods do not overlap are a rotation: the collaborator leaves the
 * restaurant and comes back, and his history stays valid.
 */
public class DuplicateAssignmentException extends RuntimeException {

    private final String employeeName;

    private final String restaurantName;

    /**
     * Builds the exception of a collaborator who already holds an assignment on that period.
     *
     * @param employeeName   the name of the collaborator
     * @param restaurantName the name of the restaurant
     */
    public DuplicateAssignmentException(String employeeName, String restaurantName) {
        super("Le collaborateur « " + employeeName + " » a déjà une affectation dans le restaurant « "
                + restaurantName + " » sur cette période.");
        this.employeeName = employeeName;
        this.restaurantName = restaurantName;
    }

    /**
     * The name of the collaborator who already holds an assignment.
     *
     * @return the name of the collaborator
     */
    public String getEmployeeName() {
        return employeeName;
    }

    /**
     * The name of the restaurant the collaborator already holds an assignment in.
     *
     * @return the name of the restaurant
     */
    public String getRestaurantName() {
        return restaurantName;
    }
}
