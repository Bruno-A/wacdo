package net.exitvert.wacdo.controllers;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import jakarta.servlet.http.HttpServletRequest;

import net.exitvert.wacdo.views.NavBar;

/**
 * Puts the main menu in every page.
 *
 * <p>The menu is the same on every screen, and the section it highlights depends on the page
 * being displayed. Rather than repeating it in every controller, it is built once, from the path
 * of the current request.
 */
@ControllerAdvice
public class NavigationAdvice {

    @ModelAttribute("nav")
    public NavBar navigation(HttpServletRequest request) {
        return new NavBar(request.getRequestURI());
    }
}
