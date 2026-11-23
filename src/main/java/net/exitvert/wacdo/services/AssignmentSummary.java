package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Assignment;

/**
 * The read model of an assignment, as the team of a restaurant is displayed.
 *
 * <p>It is a flat view of three entities: the assignment, its collaborator and its job
 * position. The templates never read a JPA entity, and they never follow a lazy association.
 */
public record AssignmentSummary(Long id, Long employeeId, String employeeLastName, String employeeFirstName,
        String jobPositionTitle, LocalDate startDate) {

    /**
     * The view of an assignment.
     *
     * @param assignment the assignment to read
     * @return the view of the assignment
     */
    public static AssignmentSummary from(Assignment assignment) {
        return new AssignmentSummary(assignment.getId(), assignment.getEmployee().getId(),
                assignment.getEmployee().getLastName(), assignment.getEmployee().getFirstName(),
                assignment.getJobPosition().getTitle(), assignment.getStartDate());
    }
}
