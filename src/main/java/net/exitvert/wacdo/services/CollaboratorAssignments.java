package net.exitvert.wacdo.services;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * The assignments of a collaborator, as the screens that display them do.
 *
 * <p>They come in three: the ones that are running, where the collaborator works now, the ones
 * that have not started yet, and the ones that are over, which are his history.
 *
 * <p>The history is paginated, the other two are not: a collaborator is in post in one or two
 * establishments, and the list cannot grow.
 *
 * <p>It is read by the screen of the own assignments, where the collaborator is the connected one,
 * and by the sheet of the collaborator, where the administrator reads the career of somebody else.
 *
 * @param planned the assignments that have not started yet
 * @param current the assignments that are running
 * @param history the assignments that are over
 */
public record CollaboratorAssignments(List<CollaboratorAssignmentSummary> planned,
        List<CollaboratorAssignmentSummary> current, Page<CollaboratorAssignmentSummary> history) {
}
