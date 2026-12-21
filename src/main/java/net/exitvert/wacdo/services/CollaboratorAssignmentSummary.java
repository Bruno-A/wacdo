package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.AssignmentState;

/**
 * The read model of an assignment, as the assignments of a collaborator are displayed.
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
