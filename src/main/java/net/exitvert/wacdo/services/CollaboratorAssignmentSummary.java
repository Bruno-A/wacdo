package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.AssignmentState;

/**
 * The read model of an assignment, as the assignments of a collaborator are displayed.
 *
 * <p>It is a flat view of three entities: the assignment, its restaurant and its job position.
 * The templates never read a JPA entity, and they never follow a lazy association.
 *
 * <p>It also carries the state of the assignment on the day the screen is read: the collaborator
 * works there now, he starts there later, or that period is over.
 *
 * <p>It is the companion of {@link AssignmentSummary}, which carries the collaborator of the
 * assignment for the team of a restaurant: here, the collaborator is the subject of the screen,
 * and the screen knows him already.
 */
public record CollaboratorAssignmentSummary(Long id, String restaurantName, String restaurantCity,
        String jobPositionTitle, LocalDate startDate, LocalDate endDate, AssignmentState state) {

    /**
     * The view of an assignment.
     *
     * @param assignment the assignment to read
     * @param date       the day the screen is read on
     * @return the view of the assignment
     */
    public static CollaboratorAssignmentSummary from(Assignment assignment, LocalDate date) {
        return new CollaboratorAssignmentSummary(assignment.getId(), assignment.getRestaurant().getName(),
                assignment.getRestaurant().getCity(), assignment.getJobPosition().getTitle(),
                assignment.getStartDate(), assignment.getEndDate(), assignment.stateOn(date));
    }
}
