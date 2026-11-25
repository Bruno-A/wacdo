package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Assignment;

/**
 * The read model of an assignment, as the assignments of a collaborator are displayed.
 *
 * <p>It is a flat view of three entities: the assignment, its restaurant and its job position.
 * The templates never read a JPA entity, and they never follow a lazy association.
 *
 * <p>It is the companion of {@link AssignmentSummary}, which carries the collaborator of the
 * assignment for the team of a restaurant: here, the collaborator is the connected one and the
 * screen knows him already.
 */
public record MyAssignmentSummary(Long id, String restaurantName, String restaurantCity,
        String jobPositionTitle, LocalDate startDate, LocalDate endDate) {

    /**
     * The view of an assignment.
     *
     * @param assignment the assignment to read
     * @return the view of the assignment
     */
    public static MyAssignmentSummary from(Assignment assignment) {
        return new MyAssignmentSummary(assignment.getId(), assignment.getRestaurant().getName(),
                assignment.getRestaurant().getCity(), assignment.getJobPosition().getTitle(),
                assignment.getStartDate(), assignment.getEndDate());
    }

    /**
     * Whether the assignment is still running.
     *
     * @return {@code true} when the assignment has no end date
     */
    public boolean isCurrent() {
        return endDate == null;
    }
}
