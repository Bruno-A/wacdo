package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.AssignmentState;

/**
 * The read model of an assignment, as the team of a restaurant is displayed.
 *
 * <p>It is a flat view of three entities: the assignment, its collaborator and its job
 * position. The templates never read a JPA entity, and they never follow a lazy association.
 *
 * <p>It also carries the state of the assignment on the day the team is read: the collaborator
 * works there now, or he starts there later. The end date is carried as well, when it is known:
 * the administrator prepared the rotation in advance, and the collaborator leaves the restaurant
 * on that day.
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
     * <p>The collaborator is not in post: he is coming, and the team of the restaurant holds him
     * already.
     *
     * @return {@code true} when the assignment is planned
     */
    public boolean isPlanned() {
        return state == AssignmentState.PLANNED;
    }
}
