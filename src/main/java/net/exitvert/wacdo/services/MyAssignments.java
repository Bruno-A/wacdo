package net.exitvert.wacdo.services;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * The assignments of a collaborator, as the screen of his own assignments displays them.
 *
 * <p>They come in two: the ones that are still running — where he works now — and the ones that
 * ended, which are his history.
 *
 * <p>The history is paginated, the current assignments are not: a collaborator is in post in one
 * or two establishments, and the list cannot grow.
 *
 * @param current the assignments that are still running
 * @param history the assignments that ended
 */
public record MyAssignments(List<MyAssignmentSummary> current, Page<MyAssignmentSummary> history) {
}
