package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.AssignmentState;

/**
 * The read model of an assignment, as the assignments of the whole network are displayed.
 *
 * <p>It is a flat view of four entities: the assignment, its collaborator, its job position and
 * its restaurant. The templates never read a JPA entity, and they never follow a lazy
 * association.
 *
 * <p>It carries both sides of the assignment, the collaborator and the restaurant, because the
 * view of the network is a transversal one: it reads the human resources of every restaurant at
 * once, and the reader has to know who works where.
 *
 * <p>It also carries the state of the assignment on the day the screen is read: the
 * collaborator works there now, he starts there later, or that period is over.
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
     * <p>The collaborator is not in post: he is coming, and the rotation was prepared in
     * advance.
     *
     * @return {@code true} when the assignment is planned
     */
    public boolean isPlanned() {
        return state == AssignmentState.PLANNED;
    }

    /**
     * Whether the assignment is running.
     *
     * <p>The collaborator works there on the day the screen is read.
     *
     * @return {@code true} when the assignment is running
     */
    public boolean isOngoing() {
        return state == AssignmentState.ONGOING;
    }

    /**
     * Whether the assignment is over.
     *
     * <p>It is the history of the network: the collaborator has left that restaurant.
     *
     * @return {@code true} when the assignment is over
     */
    public boolean isEnded() {
        return state == AssignmentState.ENDED;
    }
}
