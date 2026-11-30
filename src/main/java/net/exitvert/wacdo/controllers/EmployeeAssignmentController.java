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

import net.exitvert.wacdo.services.AssignmentNotFoundException;
import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.AssignmentSummary;
import net.exitvert.wacdo.services.ClosedAssignmentException;
import net.exitvert.wacdo.services.DuplicateAssignmentException;
import net.exitvert.wacdo.services.EditableAssignment;
import net.exitvert.wacdo.services.EmployeeDetail;
import net.exitvert.wacdo.services.EmployeeNotFoundException;
import net.exitvert.wacdo.services.EmployeeService;
import net.exitvert.wacdo.services.EndDateBeforeStartDateException;
import net.exitvert.wacdo.services.JobPositionNotFoundException;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.MissingStartDateException;
import net.exitvert.wacdo.services.RestaurantNotFoundException;
import net.exitvert.wacdo.services.RestaurantService;
import net.exitvert.wacdo.services.StartDateBeforeHireDateException;

/**
 * HTTP entry points of the screens that edit an assignment.
 *
 * <p>The assignment belongs to a collaborator, and it is edited from his sheet: the collaborator
 * comes from the path of the screen, and nothing in the request can read the assignments of
 * somebody else.
 *
 * <p>The controller only reads the request parameters and hands them over to the service. It
 * holds no business rule: when an assignment may be edited, and what it may hold, is decided by
 * {@link AssignmentService}.
 */
@Controller
public class EmployeeAssignmentController {

    private final AssignmentService assignmentService;

    private final JobPositionService jobPositionService;

    private final RestaurantService restaurantService;

    private final EmployeeService employeeService;

    private final Clock clock;

    /**
     * Builds the controller of the screen that edits an assignment.
     *
     * @param assignmentService the service holding the rules of the assignments
     * @param jobPositionService the service holding the rules of the job positions
     * @param restaurantService the service holding the rules of the restaurants
     * @param employeeService   the service holding the rules of the collaborators
     * @param clock             the clock the current day is read from
     */
    public EmployeeAssignmentController(AssignmentService assignmentService, JobPositionService jobPositionService,
            RestaurantService restaurantService, EmployeeService employeeService, Clock clock) {
        this.assignmentService = assignmentService;
        this.jobPositionService = jobPositionService;
        this.restaurantService = restaurantService;
        this.employeeService = employeeService;
        this.clock = clock;
    }

    /**
     * Displays the form creating an assignment for a collaborator.
     *
     * <p>The collaborator is the one of the path, and he is the one who is being assigned: he is
     * displayed on the form, and he cannot be changed by the request. The restaurant he joins is
     * chosen by the administrator.
     *
     * @param employeeId identifier of the collaborator who is assigned
     * @param model      the model of the view
     * @return the name of the template of the form
     */
    @GetMapping("/employees/{employeeId}/assignments/new")
    public String creationForm(@PathVariable Long employeeId, Model model) {
        return creationForm(employeeId, new EmployeeAssignmentForm(LocalDate.now(clock)), model);
    }

    /**
     * Creates the assignment described by the form.
     *
     * <p>The restaurant, the job position and the start date have to be filled in, and the
     * assignment cannot start before the collaborator was hired. When one of these rules refuses
     * the creation, the form is displayed again with the reason of the refusal, and the values
     * the user typed are kept.
     *
     * <p>The collaborator is the one of the path: the assignment joins him to the chosen
     * restaurant, and the browser is sent back to his sheet.
     *
     * @param employeeId        identifier of the collaborator who is assigned
     * @param form              the form the browser sent
     * @param bindingResult     the errors the validation found in the form
     * @param model             the model of the view
     * @param redirectAttributes the attributes carried to the sheet after the creation
     * @return the name of the template of the form, or the redirect to the sheet
     */
    @PostMapping("/employees/{employeeId}/assignments")
    public String create(@PathVariable Long employeeId,
            @Valid @ModelAttribute("form") EmployeeAssignmentForm form, BindingResult bindingResult, Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return creationForm(employeeId, form, model);
        }

        AssignmentSummary created;

        try {
            created = assignmentService.create(form.getRestaurantId(), employeeId, form.getJobPositionId(),
                    form.getStartDate());
        } catch (RestaurantNotFoundException exception) {
            bindingResult.rejectValue("restaurantId", "notFound", exception.getMessage());
            return creationForm(employeeId, form, model);
        } catch (JobPositionNotFoundException exception) {
            bindingResult.rejectValue("jobPositionId", "notFound", exception.getMessage());
            return creationForm(employeeId, form, model);
        } catch (MissingStartDateException exception) {
            bindingResult.rejectValue("startDate", "required", exception.getMessage());
            return creationForm(employeeId, form, model);
        } catch (StartDateBeforeHireDateException exception) {
            bindingResult.rejectValue("startDate", "beforeHireDate", exception.getMessage());
            return creationForm(employeeId, form, model);
        } catch (DuplicateAssignmentException exception) {
            bindingResult.rejectValue("restaurantId", "duplicate", exception.getMessage());
            return creationForm(employeeId, form, model);
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "Le collaborateur « " + created.employeeLastName() + " " + created.employeeFirstName()
                        + " » a été affecté à la fonction « " + created.jobPositionTitle() + " ».");

        return "redirect:/employees/" + employeeId;
    }

    /**
     * Displays the form editing an assignment of a collaborator.
     *
     * @param employeeId   identifier of the collaborator the assignment belongs to
     * @param assignmentId identifier of the assignment
     * @param model        the model of the view
     * @return the name of the template of the form
     */
    @GetMapping("/employees/{employeeId}/assignments/{assignmentId}/edit")
    public String editForm(@PathVariable Long employeeId, @PathVariable Long assignmentId, Model model) {
        EditableAssignment assignment = assignmentService.findEditable(employeeId, assignmentId);

        AssignmentEditForm form = new AssignmentEditForm();
        form.setJobPositionId(assignment.jobPositionId());
        form.setStartDate(assignment.startDate());
        form.setEndDate(assignment.endDate());

        return editForm(employeeId, assignment, form, model);
    }

    /**
     * Edits the assignment described by the form.
     *
     * <p>The job position, the start date and the end date are edited. The end date closes the
     * assignment: it is the last day the collaborator works there, and it cannot precede the
     * start date. When one of these rules refuses the edition, the form is displayed again with
     * the reason of the refusal, and the values the user typed are kept.
     *
     * @param employeeId         identifier of the collaborator the assignment belongs to
     * @param assignmentId       identifier of the assignment being edited
     * @param form               the form the browser sent
     * @param bindingResult      the errors the validation found in the form
     * @param model              the model of the view
     * @param redirectAttributes the attributes carried after the edition
     * @return the name of the template of the form, or the redirect to the listing
     */
    @PostMapping("/employees/{employeeId}/assignments/{assignmentId}")
    public String edit(@PathVariable Long employeeId, @PathVariable Long assignmentId,
            @Valid @ModelAttribute("form") AssignmentEditForm form, BindingResult bindingResult, Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return editForm(employeeId, assignmentService.findEditable(employeeId, assignmentId), form, model);
        }

        try {
            assignmentService.edit(employeeId, assignmentId, form.getJobPositionId(), form.getStartDate(),
                    form.getEndDate());
        } catch (JobPositionNotFoundException exception) {
            bindingResult.rejectValue("jobPositionId", "notFound", exception.getMessage());
            return editForm(employeeId, assignmentService.findEditable(employeeId, assignmentId), form, model);
        } catch (StartDateBeforeHireDateException exception) {
            bindingResult.rejectValue("startDate", "beforeHireDate", exception.getMessage());
            return editForm(employeeId, assignmentService.findEditable(employeeId, assignmentId), form, model);
        } catch (EndDateBeforeStartDateException exception) {
            bindingResult.rejectValue("endDate", "beforeStartDate", exception.getMessage());
            return editForm(employeeId, assignmentService.findEditable(employeeId, assignmentId), form, model);
        } catch (DuplicateAssignmentException exception) {
            bindingResult.rejectValue("startDate", "overlapping", exception.getMessage());
            return editForm(employeeId, assignmentService.findEditable(employeeId, assignmentId), form, model);
        }

        redirectAttributes.addFlashAttribute("successMessage", "L’affectation a été modifiée.");

        return "redirect:/employees/" + employeeId;
    }

    /**
     * The creation form, holding the values the user typed.
     *
     * @param employeeId identifier of the collaborator who is assigned
     * @param form       the form of the assignment being created
     * @param model      the model of the view
     * @return the name of the template of the form
     */
    private String creationForm(Long employeeId, EmployeeAssignmentForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("action", "/employees/" + employeeId + "/assignments");
        model.addAttribute("cancel", "/employees/" + employeeId);
        model.addAttribute("employee", employeeService.findById(employeeId));
        model.addAttribute("restaurants", restaurantService.findAll());
        model.addAttribute("jobPositions", jobPositionService.findAll());
        return "assignments/new";
    }

    /**
     * The form of the edition, holding the values the user typed.
     *
     * @param employeeId identifier of the collaborator the assignment belongs to
     * @param assignment the assignment being edited
     * @param form       the form of the assignment
     * @param model      the model of the view
     * @return the name of the template of the form
     */
    private String editForm(Long employeeId, EditableAssignment assignment, AssignmentEditForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("assignment", assignment);
        model.addAttribute("action", "/employees/" + employeeId + "/assignments/" + assignment.id());
        model.addAttribute("cancel", "/employees/" + employeeId);
        model.addAttribute("jobPositions", jobPositionService.findAll());
        return "assignments/edit";
    }

    /**
     * A collaborator that cannot be found has no screen to display: the client is told that the
     * page it asked for does not exist.
     *
     * @return the name of the template of the error page
     */
    @ExceptionHandler(EmployeeNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String employeeNotFound() {
        return "error/404";
    }

    /**
     * An assignment that cannot be found has no screen to display: the client is told that the
     * page it asked for does not exist.
     *
     * @return the name of the template of the error page
     */
    @ExceptionHandler(AssignmentNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String assignmentNotFound() {
        return "error/404";
    }

    /**
     * An assignment that is over is the history of the collaborator: the history is read-only,
     * and the screen does not exist either.
     *
     * @return the name of the template of the error page
     */
    @ExceptionHandler(ClosedAssignmentException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String closedAssignment() {
        return "error/404";
    }
}
