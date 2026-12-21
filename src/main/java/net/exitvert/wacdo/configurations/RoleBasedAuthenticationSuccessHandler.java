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
 */
@Component
public class RoleBasedAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private static final Map<Role, String> LANDING_PAGES = Map.of(
            Role.ADMIN, "/",
            Role.MANAGER, "/affectations",
            Role.COLLAB, "/my-assignments");

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException {
        response.sendRedirect(landingPageOf(authentication));
    }

    private String landingPageOf(Authentication authentication) {
        return AuthenticatedRole.of(authentication)
                .map(role -> LANDING_PAGES.getOrDefault(role, "/"))
                .orElse("/");
    }
}
