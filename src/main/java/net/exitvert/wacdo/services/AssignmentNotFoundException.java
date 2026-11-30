package net.exitvert.wacdo.services;

/**
 * Raised when an assignment cannot be found.
 *
 * <p>An assignment that belongs to another collaborator does not exist for the one whose screen
 * asked for it: the identifier of a collaborator is part of the rule, and no request can read the
 * assignments of somebody else.
 */
public class AssignmentNotFoundException extends RuntimeException {

    /**
     * Builds the exception of an assignment that cannot be found.
     *
     * @param assignmentId identifier of the assignment that was asked for
     */
    public AssignmentNotFoundException(Long assignmentId) {
        super("L’affectation « " + assignmentId + " » n’existe pas.");
    }
}
