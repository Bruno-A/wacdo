package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.AssignmentState;

/**
 * The read model of an assignment, as the team of a restaurant is displayed.
 */
public record AssignmentSummary(Long id, Long employeeId, String employeeLastName, String employeeFirstName,
        String jobPositionTitle, LocalDate startDate, LocalDate endDate, AssignmentState state) {

    /**
     * The view of an assignment.
     *
     * @param assignment the assignment to read
     * @param date       the day the team is read on
     * @return the view of the assignment
     */
    public static AssignmentSummary from(Assignment assignment, LocalDate date) {
        return new AssignmentSummary(assignment.getId(), assignment.getEmployee().getId(),
                assignment.getEmployee().getLastName(), assignment.getEmployee().getFirstName(),
                assignment.getJobPosition().getTitle(), assignment.getStartDate(), assignment.getEndDate(),
                assignment.stateOn(date));
    }

    /**
     * Whether the assignment has not started yet.
     *
     * @return {@code true} when the assignment is planned
     */
    public boolean isPlanned() {
        return state == AssignmentState.PLANNED;
    }
}
