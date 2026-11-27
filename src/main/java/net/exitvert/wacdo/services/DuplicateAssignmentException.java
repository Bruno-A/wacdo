package net.exitvert.wacdo.services;

/**
 * Raised when a collaborator is assigned twice to the same restaurant.
 *
 * <p>A collaborator is in post in a restaurant once: a second assignment in the same
 * restaurant would put him twice in the same team, and the application has to refuse it rather
 * than to store a row nobody can read.
 *
 * <p>Only the assignments that are still running count: a collaborator who left the restaurant
 * and came back is a rotation, and his history stays valid.
 */
public class DuplicateAssignmentException extends RuntimeException {

    private final String employeeName;

    private final String restaurantName;

    /**
     * Builds the exception of a collaborator who is already in post in the restaurant.
     *
     * @param employeeName   the name of the collaborator
     * @param restaurantName the name of the restaurant
     */
    public DuplicateAssignmentException(String employeeName, String restaurantName) {
        super("Le collaborateur « " + employeeName + " » a déjà une affectation en poste dans le restaurant « "
                + restaurantName + " ».");
        this.employeeName = employeeName;
        this.restaurantName = restaurantName;
    }

    /**
     * The name of the collaborator who is already in post.
     *
     * @return the name of the collaborator
     */
    public String getEmployeeName() {
        return employeeName;
    }

    /**
     * The name of the restaurant the collaborator is already in post in.
     *
     * @return the name of the restaurant
     */
    public String getRestaurantName() {
        return restaurantName;
    }
}
