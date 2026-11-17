package net.exitvert.wacdo.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The login screen.
 *
 * <p>The controller only displays the page where the collaborators type their email and their
 * password. The form is not processed here: Spring Security reads the credentials sent to
 * {@code POST /login} itself, and redirects the user according to their role.
 */
@Controller
public class LoginController {

    /**
     * Displays the login screen.
     *
     * @return the name of the template of the login screen
     */
    @GetMapping("/login")
    public String login() {
        return "login";
    }
}
