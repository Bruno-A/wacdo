package net.exitvert.wacdo.models;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/**
 * The state of an assignment, given the day it is read on.
 *
 * <p>The state is not stored: it is derived from the two dates of the assignment and from the day
 * it is read on. These tests fix the three states, and the days that stand between them.
 */
class AssignmentStateTests {

    /** The day the assignments are read on. */
    private static final LocalDate DAY = LocalDate.of(2026, 11, 27);

    @Test
    void anAssignmentThatHasNotStartedIsPlanned() {
        Assignment assignment = assignment(DAY.plusDays(1), null);

        assertThat(assignment.stateOn(DAY)).isEqualTo(AssignmentState.PLANNED);
    }

    @Test
    void anAssignmentThatRunsIsOnGoing() {
        Assignment assignment = assignment(DAY.minusDays(30), null);

        assertThat(assignment.stateOn(DAY)).isEqualTo(AssignmentState.ONGOING);
    }

    @Test
    void anAssignmentThatEndedIsEnded() {
        Assignment assignment = assignment(DAY.minusDays(30), DAY.minusDays(1));

        assertThat(assignment.stateOn(DAY)).isEqualTo(AssignmentState.ENDED);
    }

    /**
     * The end date is the last day the collaborator works: an assignment that ends today still
     * holds him for the day.
     */
    @Test
    void anAssignmentThatEndsTodayIsStillOnGoing() {
        Assignment assignment = assignment(DAY.minusDays(30), DAY);

        assertThat(assignment.stateOn(DAY)).isEqualTo(AssignmentState.ONGOING);
    }

    @Test
    void anAssignmentThatStartsTodayIsOnGoing() {
        Assignment assignment = assignment(DAY, null);

        assertThat(assignment.stateOn(DAY)).isEqualTo(AssignmentState.ONGOING);
    }

    /**
     * An assignment that ends in the future is not over: the collaborator holds it until that
     * day. It is how a rotation is prepared.
     */
    @Test
    void anAssignmentThatEndsLaterIsNotOver() {
        Assignment assignment = assignment(DAY.minusDays(30), DAY.plusDays(60));

        assertThat(assignment.stateOn(DAY)).isEqualTo(AssignmentState.ONGOING);
    }

    /**
     * An assignment that starts later is planned, even when it has no end date: it is not
     * running yet.
     */
    @Test
    void anAssignmentThatStartsLaterIsPlannedEvenWhenItGoesOn() {
        Assignment assignment = assignment(DAY.plusMonths(3), null);

        assertThat(assignment.stateOn(DAY)).isEqualTo(AssignmentState.PLANNED);
    }

    /**
     * The assignment of the given period.
     *
     * @param startDate the day the assignment starts on
     * @param endDate   the day it ends on, {@code null} when it goes on
     * @return the assignment
     */
    private static Assignment assignment(LocalDate startDate, LocalDate endDate) {
        Assignment assignment = new Assignment();
        assignment.setStartDate(startDate);
        assignment.setEndDate(endDate);
        return assignment;
    }
}
