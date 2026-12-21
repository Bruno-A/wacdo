package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.AssignmentState;

/**
 * The read model of an assignment, as the assignments of the whole network are displayed.
 */
public record NetworkAssignmentSummary(Long id, Long employeeId, String employeeLastName,
        String employeeFirstName, String jobPositionTitle, Long restaurantId, String restaurantName,
        String restaurantCity, LocalDate startDate, LocalDate endDate, AssignmentState state) {

    /**
     * The view of an assignment.
     *
     * @param assignment the assignment to read
     * @param date       the day the screen is read on
     * @return the view of the assignment
     */
    public static NetworkAssignmentSummary from(Assignment assignment, LocalDate date) {
        return new NetworkAssignmentSummary(assignment.getId(), assignment.getEmployee().getId(),
                assignment.getEmployee().getLastName(), assignment.getEmployee().getFirstName(),
                assignment.getJobPosition().getTitle(), assignment.getRestaurant().getId(),
                assignment.getRestaurant().getName(), assignment.getRestaurant().getCity(),
                assignment.getStartDate(), assignment.getEndDate(), assignment.stateOn(date));
    }

    /**
     * Whether the assignment has not started yet.
     *
     * @return {@code true} when the assignment is planned
     */
    public boolean isPlanned() {
        return state == AssignmentState.PLANNED;
    }

    /**
     * Whether the assignment is running.
     *
     * @return {@code true} when the assignment is running
     */
    public boolean isOngoing() {
        return state == AssignmentState.ONGOING;
    }

    /**
     * Whether the assignment is over.
     *
     * @return {@code true} when the assignment is over
     */
    public boolean isEnded() {
        return state == AssignmentState.ENDED;
    }
}
