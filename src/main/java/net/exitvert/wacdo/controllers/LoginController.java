package net.exitvert.wacdo.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The login screen.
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
