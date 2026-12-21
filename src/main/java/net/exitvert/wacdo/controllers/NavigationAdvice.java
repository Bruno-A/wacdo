package net.exitvert.wacdo.controllers;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import jakarta.servlet.http.HttpServletRequest;

import net.exitvert.wacdo.configurations.AuthenticatedRole;
import net.exitvert.wacdo.models.Role;
import net.exitvert.wacdo.views.NavBar;

/**
 * Puts the main menu in every page.
 */
@ControllerAdvice
public class NavigationAdvice {

    private static final String LOGIN_PATH = "/login";

    /**
     * The main menu of the current page.
     *
     * @param request the request being served
     * @return the menu of the page, {@code null} on the login screen
     */
    @ModelAttribute("nav")
    public NavBar navigation(HttpServletRequest request) {
        if (isLoginPage(request)) {
            return null;
        }

        return new NavBar(request.getRequestURI(), role());
    }

    /**
     * The email of the connected user, {@code null} when nobody is connected.
     *
     * @param request the request being served
     * @return the email of the connected user, {@code null} when there is none
     */
    @ModelAttribute("connectedUser")
    public String connectedUser(HttpServletRequest request) {
        if (isLoginPage(request)) {
            return null;
        }

        Authentication authentication = currentAuthentication();

        if (!AuthenticatedRole.of(authentication).isPresent()) {
            return null;
        }

        return authentication.getName();
    }

    private Role role() {
        return AuthenticatedRole.of(currentAuthentication()).orElse(null);
    }

    private Authentication currentAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private boolean isLoginPage(HttpServletRequest request) {
        return LOGIN_PATH.equals(request.getRequestURI());
    }
}
