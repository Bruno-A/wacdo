package net.exitvert.wacdo.services;

/**
 * Raised when a collaborator is given the rights of administration without a password.
 *
 * <p>An administrator reaches the administration screens, and only an authenticated user
 * reaches them: an administrator without a password would have no account to connect with, and
 * the rights could never be used.
 */
public class MissingAdminPasswordException extends RuntimeException {

    /**
     * Builds the exception of a collaborator that cannot be an administrator without a password.
     */
    public MissingAdminPasswordException() {
        super("Un administrateur doit avoir un mot de passe : il a besoin d’un compte pour se connecter.");
    }
}
