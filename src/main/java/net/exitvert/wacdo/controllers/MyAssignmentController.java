package net.exitvert.wacdo.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import net.exitvert.wacdo.configurations.CollaboratorPrincipal;
import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.CollaboratorAssignments;

/**
 * The screen of the assignments of the connected collaborator.
 *
 * <p>It is read-only: a collaborator consults his assignments, he does not change them. The
 * administrator changes them from the restaurant or from the collaborator, not from here.
 *
 * <p>The collaborator is the connected one, and the session holds his identifier: nothing in
 * the request can ask for the assignments of somebody else.
 */
@Controller
public class MyAssignmentController {

    private final AssignmentService assignmentService;

    /**
     * Builds the controller of the screen of the assignments of the connected collaborator.
     *
     * @param assignmentService the service holding the rules of the assignments
     */
    public MyAssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    /**
     * Displays the assignments of the connected collaborator: the ones that are running, the ones
     * that have not started yet, and the ones that are over.
     *
     * @param principal the collaborator connected to the application
     * @param page      zero-based index of the requested page of the history, negative values are
     *                  read as the first page
     * @param model     the model of the view
     * @return the name of the template of the screen
     */
    @GetMapping("/my-assignments")
    public String mine(@AuthenticationPrincipal CollaboratorPrincipal principal,
            @RequestParam(defaultValue = "0") int page, Model model) {

        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Les affectations du collaborateur connecté sont demandées.");
        }

        CollaboratorAssignments assignments = assignmentService.findMyAssignments(principal.getId(), page);

        model.addAttribute("planned", assignments.planned());
        model.addAttribute("current", assignments.current());
        model.addAttribute("history", assignments.history().getContent());
        model.addAttribute("page", assignments.history().getNumber());
        model.addAttribute("totalPages", assignments.history().getTotalPages());
        model.addAttribute("totalHistory", assignments.history().getTotalElements());

        return "assignments/mine";
    }
}
