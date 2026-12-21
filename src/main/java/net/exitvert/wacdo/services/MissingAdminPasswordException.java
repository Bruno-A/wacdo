package net.exitvert.wacdo.services;

/**
 * Raised when a collaborator is given the rights of administration without a password.
 */
public class MissingAdminPasswordException extends RuntimeException {

    /**
     * Builds the exception of a collaborator that cannot be an administrator without a password.
     */
    public MissingAdminPasswordException() {
        super("Un administrateur doit avoir un mot de passe : il a besoin d’un compte pour se connecter.");
    }
}
