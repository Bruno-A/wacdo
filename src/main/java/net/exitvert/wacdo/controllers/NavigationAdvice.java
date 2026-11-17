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
 *
 * <p>The menu is the same on every screen, and the section it highlights depends on the page
 * being displayed. Rather than repeating it in every controller, it is built once, from the path
 * of the current request and the role of the connected user.
 *
 * <p>The connected user is put in the model as well, for the logout button of the banner.
 */
@ControllerAdvice
public class NavigationAdvice {

    /** The path of the login screen: it shows the brand, but no menu. */
    private static final String LOGIN_PATH = "/login";

    /**
     * The main menu of the current page.
     *
     * <p>The login screen shows the brand but no menu, so nothing is put in the model there.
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
     * <p>An anonymous visitor carries an authentication too, but it names no collaborator: it
     * is not displayed. The login screen shows neither the menu nor the logout button.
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

        if (authentication == null || !AuthenticatedRole.of(authentication).isPresent()) {
            return null;
        }

        return authentication.getName();
    }

    /**
     * The role of the connected user, {@code null} when nobody is connected.
     *
     * @return the role of the connected user, {@code null} when there is none
     */
    private Role role() {
        return AuthenticatedRole.of(currentAuthentication()).orElse(null);
    }

    /**
     * The authentication of the current request, {@code null} when there is none.
     *
     * @return the authentication of the current request, {@code null} when there is none
     */
    private Authentication currentAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * Whether the request targets the login screen.
     *
     * @param request the request being served
     * @return {@code true} when the request targets the login screen
     */
    private boolean isLoginPage(HttpServletRequest request) {
        return LOGIN_PATH.equals(request.getRequestURI());
    }
}
