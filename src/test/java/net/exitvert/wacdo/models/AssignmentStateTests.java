package net.exitvert.wacdo.models;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class AssignmentStateTests {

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

    @Test
    void anAssignmentThatEndsLaterIsNotOver() {
        Assignment assignment = assignment(DAY.minusDays(30), DAY.plusDays(60));

        assertThat(assignment.stateOn(DAY)).isEqualTo(AssignmentState.ONGOING);
    }

    @Test
    void anAssignmentThatStartsLaterIsPlannedEvenWhenItGoesOn() {
        Assignment assignment = assignment(DAY.plusMonths(3), null);

        assertThat(assignment.stateOn(DAY)).isEqualTo(AssignmentState.PLANNED);
    }

    private static Assignment assignment(LocalDate startDate, LocalDate endDate) {
        Assignment assignment = new Assignment();
        assignment.setStartDate(startDate);
        assignment.setEndDate(endDate);
        return assignment;
    }
}
