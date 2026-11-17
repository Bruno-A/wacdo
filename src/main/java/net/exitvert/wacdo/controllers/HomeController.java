package net.exitvert.wacdo.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The home screen, the entry point of the application.
 *
 * <p>It carries no business rule: it only names the application and lets the layout fragment
 * render the menu, which already offers the sections the connected user may reach.
 */
@Controller
public class HomeController {

    /**
     * Displays the home screen.
     *
     * @param model the model of the view
     * @return the name of the template of the home screen
     */
    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("applicationName", "WacDO");
        return "home";
    }
}
