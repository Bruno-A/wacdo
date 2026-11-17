package net.exitvert.wacdo.configurations;

import java.io.IOException;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import net.exitvert.wacdo.models.Role;

/**
 * Sends an authenticated user to the screen that belongs to their role.
 *
 * <p>Spring Security would redirect to the page the user asked for, or to the root of the
 * application. Neither tells a collaborator apart from an administrator, so the landing page
 * is chosen from the role carried by the authentication.
 */
@Component
public class RoleBasedAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    /** The screen each role lands on after a successful login. */
    private static final Map<Role, String> LANDING_PAGES = Map.of(
            Role.ADMIN, "/",
            Role.MANAGER, "/affectations",
            Role.COLLAB, "/mes-affectations");

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException {
        response.sendRedirect(landingPageOf(authentication));
    }

    /**
     * The landing page of the role carried by the authentication.
     *
     * <p>An authentication carrying no role of the application lands on the root.
     *
     * @param authentication the authentication of the user who just logged in
     * @return the path of the screen the user lands on
     */
    private String landingPageOf(Authentication authentication) {
        return AuthenticatedRole.of(authentication)
                .map(role -> LANDING_PAGES.getOrDefault(role, "/"))
                .orElse("/");
    }
}
