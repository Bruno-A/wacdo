package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.AssignmentState;

/**
 * The read model of an assignment, as the screen that edits it displays it.
 *
 * <p>It carries the collaborator and the restaurant the assignment belongs to — neither of them is
 * editable — and the fields the administrator changes: the job position, the start date and the
 * end date.
 */
public record EditableAssignment(Long id, String employeeName, String restaurantName, Long jobPositionId,
        String jobPositionTitle, LocalDate startDate, LocalDate endDate, AssignmentState state) {

    /**
     * The view of an assignment.
     *
     * @param assignment the assignment to read
     * @param date       the day the screen is read on
     * @return the view of the assignment
     */
    public static EditableAssignment from(Assignment assignment, LocalDate date) {
        return new EditableAssignment(assignment.getId(),
                assignment.getEmployee().getLastName() + " " + assignment.getEmployee().getFirstName(),
                assignment.getRestaurant().getName(), assignment.getJobPosition().getId(),
                assignment.getJobPosition().getTitle(), assignment.getStartDate(), assignment.getEndDate(),
                assignment.stateOn(date));
    }
}
