package net.exitvert.wacdo.services;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * The assignments of a collaborator, as the screens that display them do.
 *
 * @param planned the assignments that have not started yet
 * @param current the assignments that are running
 * @param history the assignments that are over
 */
public record CollaboratorAssignments(List<CollaboratorAssignmentSummary> planned,
        List<CollaboratorAssignmentSummary> current, Page<CollaboratorAssignmentSummary> history) {
}
