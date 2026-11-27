package net.exitvert.wacdo.services;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * The assignments of a collaborator, as the screen of his own assignments displays them.
 *
 * <p>They come in three: the ones that are running, where he works now, the ones that have not
 * started yet, and the ones that are over, which are his history.
 *
 * <p>The history is paginated, the other two are not: a collaborator is in post in one or two
 * establishments, and the list cannot grow.
 *
 * @param planned the assignments that have not started yet
 * @param current the assignments that are running
 * @param history the assignments that are over
 */
public record MyAssignments(List<MyAssignmentSummary> planned, List<MyAssignmentSummary> current,
        Page<MyAssignmentSummary> history) {
}
