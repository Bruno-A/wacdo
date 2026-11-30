package net.exitvert.wacdo.services;

/**
 * Raised when an email is already taken by another active collaborator.
 *
 * <p>Two emails are the same when they differ neither by their case nor by their accents: a
 * user typing "RONALD.MCROY@WACDO.FR" is naming "ronald.mcroy@wacdo.fr", and the application
 * has to tell him that the email is already taken rather than to store a second row.
 *
 * <p>A collaborator that is soft deleted does not hold its email any more: the email of a
 * collaborator who left the company can be given to a new one.
 */
public class DuplicateEmployeeEmailException extends RuntimeException {

    /**
     * @param email the email that is already taken
     */
    public DuplicateEmployeeEmailException(String email) {
        super("Un collaborateur porte déjà l’email « " + email + " ».");
    }
}
