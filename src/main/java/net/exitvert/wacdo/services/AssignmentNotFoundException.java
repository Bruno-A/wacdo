package net.exitvert.wacdo.services;

/**
 * Raised when an assignment cannot be found.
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
