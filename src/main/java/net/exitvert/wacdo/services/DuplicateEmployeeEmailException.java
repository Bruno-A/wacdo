package net.exitvert.wacdo.services;

/**
 * Raised when an email is already taken by another active collaborator.
 */
public class DuplicateEmployeeEmailException extends RuntimeException {

    /**
     * @param email the email that is already taken
     *
     */
    public DuplicateEmployeeEmailException(String email) {
        super("Un collaborateur porte déjà l’email « " + email + " ».");
    }
}
