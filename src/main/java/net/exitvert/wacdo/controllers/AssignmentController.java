package net.exitvert.wacdo.controllers;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.AssignmentSummary;
import net.exitvert.wacdo.services.DuplicateAssignmentException;
import net.exitvert.wacdo.services.EmployeeNotFoundException;
import net.exitvert.wacdo.services.EmployeeService;
import net.exitvert.wacdo.services.EmployeeSummary;
import net.exitvert.wacdo.services.JobPositionNotFoundException;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.JobPositionSummary;
import net.exitvert.wacdo.services.MissingStartDateException;
import net.exitvert.wacdo.services.RestaurantDetail;
import net.exitvert.wacdo.services.RestaurantNotFoundException;
import net.exitvert.wacdo.services.RestaurantService;
import net.exitvert.wacdo.services.StartDateBeforeHireDateException;

/**
 * HTTP entry points of the assignment screens.
 *
 * <p>The assignment is created from the restaurant whose team is being completed: the
 * restaurant comes from the path of the screen, and it is displayed on the form rather than
 * chosen by the user.
 *
 * <p>The controller only reads the request parameters and hands them over to the services. It
 * holds no business rule: which collaborators and which job positions may be assigned, and
 * when an assignment may start, is decided by {@link AssignmentService},
 * {@link EmployeeService}, {@link JobPositionService} and {@link RestaurantService}.
 */
@Controller
public class AssignmentController {

    private final AssignmentService assignmentService;

    private final RestaurantService restaurantService;

    private final EmployeeService employeeService;

    private final JobPositionService jobPositionService;

    private final Clock clock;

    /**
     * Builds the controller of the assignment screens.
     *
     * @param assignmentService the service holding the rules of the assignments
     * @param restaurantService  the service holding the rules of the restaurants
     * @param employeeService    the service holding the rules of the collaborators
     * @param jobPositionService the service holding the rules of the job positions
     * @param clock              the clock the current day is read from
     */
    public AssignmentController(AssignmentService assignmentService, RestaurantService restaurantService,
            EmployeeService employeeService, JobPositionService jobPositionService, Clock clock) {
        this.assignmentService = assignmentService;
        this.restaurantService = restaurantService;
        this.employeeService = employeeService;
        this.jobPositionService = jobPositionService;
        this.clock = clock;
    }

    /**
     * Displays the form creating an assignment in a restaurant.
     *
     * <p>The restaurant is the one of the path, and it is the one whose team is being
     * completed: it is displayed on the form, and it cannot be changed.
     *
     * @param restaurantId the identifier of the restaurant the collaborator joins
     * @param model        the model of the view
     * @return the name of the template of the form
     */
    @GetMapping("/restaurants/{restaurantId}/assignments/new")
    public String creationForm(@PathVariable Long restaurantId, Model model) {
        return creationForm(restaurantId, new AssignmentForm(LocalDate.now(clock)), model);
    }

    /**
     * Creates the assignment described by the form.
     *
     * <p>The collaborator, the job position and the start date have to be filled in, and the
     * assignment cannot start before the collaborator was hired. When one of these rules
     * refuses the creation, the form is displayed again with the reason of the refusal, and the
     * values the user typed are kept.
     *
     * <p>The restaurant the collaborator joins is the one of the path: the assignment appears in
     * the team in post of that restaurant, and the browser is sent back to its screen.
     *
     * @param restaurantId      the identifier of the restaurant the collaborator joins
     * @param form              the form the browser sent
     * @param bindingResult     the errors the validation found in the form
     * @param model             the model of the view
     * @param redirectAttributes the attributes carried to the restaurant after the creation
     * @return the name of the template of the form, or the redirect to the restaurant
     */
    @PostMapping("/restaurants/{restaurantId}/assignments")
    public String create(@PathVariable Long restaurantId, @Valid @ModelAttribute("form") AssignmentForm form,
            BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return creationForm(restaurantId, form, model);
        }

        AssignmentSummary created;

        try {
            created = assignmentService.create(restaurantId, form.getEmployeeId(), form.getJobPositionId(),
                    form.getStartDate());
        } catch (EmployeeNotFoundException exception) {
            bindingResult.rejectValue("employeeId", "notFound", exception.getMessage());
            return creationForm(restaurantId, form, model);
        } catch (JobPositionNotFoundException exception) {
            bindingResult.rejectValue("jobPositionId", "notFound", exception.getMessage());
            return creationForm(restaurantId, form, model);
        } catch (MissingStartDateException exception) {
            bindingResult.rejectValue("startDate", "required", exception.getMessage());
            return creationForm(restaurantId, form, model);
        } catch (StartDateBeforeHireDateException exception) {
            bindingResult.rejectValue("startDate", "beforeHireDate", exception.getMessage());
            return creationForm(restaurantId, form, model);
        } catch (DuplicateAssignmentException exception) {
            bindingResult.rejectValue("employeeId", "duplicate", exception.getMessage());
            return creationForm(restaurantId, form, model);
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "Le collaborateur « " + created.employeeLastName() + " " + created.employeeFirstName()
                        + " » a été affecté à la fonction « " + created.jobPositionTitle() + " ».");

        return "redirect:/restaurants/" + restaurantId;
    }

    /**
     * A restaurant that does not exist has no screen to display: the client is told that the
     * page it asked for does not exist.
     *
     * @return the name of the template of the error page
     */
    @ExceptionHandler(RestaurantNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String restaurantNotFound() {
        return "error/404";
    }

    /**
     * The creation form, holding the values the user typed.
     *
     * @param restaurantId the identifier of the restaurant the collaborator joins
     * @param form         the form of the assignment being created
     * @param model        the model of the view
     * @return the name of the template of the form
     */
    private String creationForm(Long restaurantId, AssignmentForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("action", "/restaurants/" + restaurantId + "/assignments");
        model.addAttribute("restaurant", restaurantService.findById(restaurantId));
        model.addAttribute("employees", employeeService.findAssignable(restaurantId));
        model.addAttribute("jobPositions", jobPositionService.findAll());
        return "assignments/form";
    }
}
