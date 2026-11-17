package net.exitvert.wacdo.configurations;

import java.util.Optional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import net.exitvert.wacdo.models.Role;

/**
 * The role of the connected user, read from the authentication.
 *
 * <p>Spring Security names the authorities after the roles of the application, prefixed with
 * {@code ROLE_}. This class is the single place where that naming is understood, so that the
 * role of a user is never read twice in two different ways.
 */
public final class AuthenticatedRole {

    private AuthenticatedRole() {
    }

    /**
     * The role of the connected user.
     *
     * @param authentication the authentication of the current request, possibly {@code null}
     * @return the role, or an empty optional when nobody is connected or when the
     *         authentication carries no role of the application
     */
    public static Optional<Role> of(Authentication authentication) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }

        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(Role::fromAuthority)
                .flatMap(Optional::stream)
                .findFirst();
    }
}
