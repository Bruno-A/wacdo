package net.exitvert.wacdo.controllers;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.CollaboratorAssignments;
import net.exitvert.wacdo.services.DuplicateEmployeeEmailException;
import net.exitvert.wacdo.services.EmployeeDetail;
import net.exitvert.wacdo.services.EmployeeNotFoundException;
import net.exitvert.wacdo.services.EmployeeService;
import net.exitvert.wacdo.services.EmployeeSummary;
import net.exitvert.wacdo.services.HireDateAfterFirstAssignmentException;
import net.exitvert.wacdo.services.MissingAdminPasswordException;
import net.exitvert.wacdo.views.FilterPanel;

/**
 * HTTP entry points of the collaborator screens.
 *
 * <p>The controller only reads the request parameters and hands them over to the service. It
 * holds no business rule: which collaborators are visible and how they are filtered is decided by
 * {@link EmployeeService}.
 */
@Controller
public class EmployeeController {

    private final EmployeeService employeeService;

    private final AssignmentService assignmentService;

    /**
     * Builds the controller of the collaborator screens.
     *
     * @param employeeService   the service holding the rules of the collaborators
     * @param assignmentService the service holding the rules of the assignments
     */
    public EmployeeController(EmployeeService employeeService, AssignmentService assignmentService) {
        this.employeeService = employeeService;
        this.assignmentService = assignmentService;
    }

    /**
     * Displays the listing of the collaborators, filtered and paginated.
     *
     * @param lastName  searched in the last name, ignored when blank
     * @param firstName searched in the first name, ignored when blank
     * @param email     searched in the email, ignored when blank
     * @param available whether the collaborators who are available are wanted
     * @param page      zero-based index of the requested page, negative values are read as the
     *                  first page
     * @param model     the model of the view
     * @return the name of the template of the listing
     */
    @GetMapping("/employees")
    public String list(@RequestParam(required = false) String lastName,
            @RequestParam(required = false) String firstName, @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "false") boolean available,
            @RequestParam(defaultValue = "0") int page, Model model) {

        Page<EmployeeSummary> results = employeeService.search(lastName, firstName, email, available, page);

        model.addAttribute("employees", results.getContent());
        model.addAttribute("page", results.getNumber());
        model.addAttribute("totalPages", results.getTotalPages());
        model.addAttribute("totalElements", results.getTotalElements());
        model.addAttribute("available", available);
        model.addAttribute("panel", filterPanel(lastName, firstName, email, available));
        return "employees/list";
    }

    /**
     * Displays the detail of a collaborator: his assignments and his history.
     *
     * <p>The assignments come in three: the ones that have not started yet, the ones that are
     * running, and the ones that are over, which are the history of the collaborator. The
     * criteria filter the three lists at once.
     *
     * @param id          the identifier of the collaborator
     * @param jobPosition searched in the title of the job positions, ignored when blank
     * @param startDate   the date the assignment started on, ignored when blank
     * @param page        zero-based index of the requested page of the history, negative values
     *                    are read as the first page
     * @param model       the model of the view
     * @return the name of the template of the detail
     */
    @GetMapping("/employees/{id}")
    public String detail(@PathVariable Long id, @RequestParam(required = false) String jobPosition,
            @RequestParam(required = false) String startDate, @RequestParam(defaultValue = "0") int page,
            Model model) {

        EmployeeDetail employee = employeeService.findById(id);

        CollaboratorAssignments assignments = assignmentService.findCollaboratorAssignments(id, jobPosition,
                parseDate(startDate), page);

        model.addAttribute("employee", employee);
        model.addAttribute("planned", assignments.planned());
        model.addAttribute("current", assignments.current());
        model.addAttribute("history", assignments.history().getContent());
        model.addAttribute("page", assignments.history().getNumber());
        model.addAttribute("totalPages", assignments.history().getTotalPages());
        model.addAttribute("totalHistory", assignments.history().getTotalElements());
        model.addAttribute("panel", assignmentsFilterPanel(id, jobPosition, startDate));
        return "employees/detail";
    }

    /**
     * A collaborator that does not exist has no screen to display: the client is told that the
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
     * Displays the form creating a collaborator.
     *
     * @param model the model of the view
     * @return the name of the template of the form
     */
    @GetMapping("/employees/new")
    public String creationForm(Model model) {
        return creationForm(new EmployeeForm(), model);
    }

    /**
     * Creates the collaborator described by the form.
     *
     * <p>The last name, the first name, the email and the hire date have to be filled in, the
     * email has to be free, and an administrator has to have a password. When one of these
     * rules refuses the creation, the form is displayed again with the reason of the refusal,
     * and the values the user typed are kept.
     *
     * @param form              the form the browser sent
     * @param bindingResult     the errors the validation found in the form
     * @param model             the model of the view
     * @param redirectAttributes the attributes carried to the listing after the creation
     * @return the name of the template of the form, or the redirect to the listing
     */
    @PostMapping("/employees")
    public String create(@Valid @ModelAttribute("form") EmployeeForm form,
            BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return creationForm(form, model);
        }

        EmployeeSummary created;

        try {
            created = employeeService.create(form.getLastName(), form.getFirstName(), form.getEmail(),
                    form.getHireDate(), form.isAdmin(), form.getPassword());
        } catch (MissingAdminPasswordException exception) {
            bindingResult.rejectValue("password", "required", exception.getMessage());
            return creationForm(form, model);
        } catch (DuplicateEmployeeEmailException exception) {
            bindingResult.rejectValue("email", "duplicate", exception.getMessage());
            return creationForm(form, model);
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "Le collaborateur « " + created.lastName() + " " + created.firstName() + " » a été créé.");

        return "redirect:/employees";
    }

    /**
     * Displays the form editing a collaborator.
     *
     * <p>The form holds the values the collaborator carries, so that the administrator edits
     * what is there and not what he remembers of it. The password is never displayed: it is
     * stored hashed, and an empty field keeps the current one.
     *
     * @param id    the identifier of the collaborator to edit
     * @param model the model of the view
     * @return the name of the template of the form
     */
    @GetMapping("/employees/{id}/edit")
    public String editionForm(@PathVariable Long id, Model model) {
        EmployeeDetail employee = employeeService.findById(id);

        return editionForm(id, new EmployeeForm(employee.lastName(), employee.firstName(), employee.email(),
                employee.hireDate(), employee.admin()), model);
    }

    /**
     * Updates the collaborator described by the form.
     *
     * <p>The last name, the first name, the email and the hire date have to be filled in, the
     * email has to be free — the collaborator may keep his own one —, an administrator has to
     * have a password, and the hire date cannot follow the first assignment of the collaborator.
     * When one of these rules refuses the edition, the form is displayed again with the reason
     * of the refusal, and the values the user typed are kept.
     *
     * <p>The browser is sent back to the sheet of the collaborator, whose assignments and
     * history are not touched by the edition.
     *
     * @param id                the identifier of the collaborator to update
     * @param form              the form the browser sent
     * @param bindingResult     the errors the validation found in the form
     * @param model             the model of the view
     * @param redirectAttributes the attributes carried to the sheet after the edition
     * @return the name of the template of the form, or the redirect to the sheet
     */
    @PostMapping("/employees/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") EmployeeForm form,
            BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return editionForm(id, form, model);
        }

        EmployeeSummary updated;

        try {
            updated = employeeService.update(id, form.getLastName(), form.getFirstName(), form.getEmail(),
                    form.getHireDate(), form.isAdmin(), form.getPassword());
        } catch (DuplicateEmployeeEmailException exception) {
            bindingResult.rejectValue("email", "duplicate", exception.getMessage());
            return editionForm(id, form, model);
        } catch (MissingAdminPasswordException exception) {
            bindingResult.rejectValue("password", "required", exception.getMessage());
            return editionForm(id, form, model);
        } catch (HireDateAfterFirstAssignmentException exception) {
            bindingResult.rejectValue("hireDate", "afterFirstAssignment", exception.getMessage());
            return editionForm(id, form, model);
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "Le collaborateur « " + updated.lastName() + " " + updated.firstName() + " » a été modifié.");

        return "redirect:/employees/" + id;
    }

    /**
     * The creation form, holding the values the user typed.
     *
     * @param form  the form of the collaborator being created
     * @param model the model of the view
     * @return the name of the template of the form
     */
    private String creationForm(EmployeeForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("editing", false);
        model.addAttribute("action", "/employees");
        model.addAttribute("cancel", "/employees");
        return "employees/form";
    }

    /**
     * The edition form, holding the values the user typed.
     *
     * @param id    the identifier of the collaborator being edited
     * @param form  the form of the collaborator being edited
     * @param model the model of the view
     * @return the name of the template of the form
     */
    private String editionForm(Long id, EmployeeForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("editing", true);
        model.addAttribute("action", "/employees/" + id);
        model.addAttribute("cancel", "/employees/" + id);
        return "employees/form";
    }

    /**
     * Builds the filter panel from the criteria currently applied to the listing.
     *
     * @param lastName  the criterion applied to the last name
     * @param firstName the criterion applied to the first name
     * @param email     the criterion applied to the email
     * @param available whether the collaborators who are available are wanted
     * @return the panel the listing renders
     */
    private FilterPanel filterPanel(String lastName, String firstName, String email, boolean available) {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("lastName", lastName);
        criteria.put("firstName", firstName);
        criteria.put("email", email);
        criteria.put("available", available ? "true" : null);
        return new FilterPanel("/employees", criteria);
    }

    /**
     * Builds the filter panel of the assignments of a collaborator.
     *
     * @param employeeId  identifier of the collaborator the assignments belong to
     * @param jobPosition the criterion applied to the job positions
     * @param startDate   the criterion applied to the start date
     * @return the panel the assignments render
     */
    private FilterPanel assignmentsFilterPanel(Long employeeId, String jobPosition, String startDate) {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("jobPosition", jobPosition);
        criteria.put("startDate", startDate);
        return new FilterPanel("/employees/" + employeeId, criteria);
    }

    /**
     * The date the assignments started on.
     *
     * <p>A date that cannot be read is ignored, rather than refused: the criterion comes from a
     * form, and a mistyped date must not break the page.
     *
     * @param startDate the date to read, ignored when blank
     * @return the date, {@code null} when it is blank or cannot be read
     */
    private static LocalDate parseDate(String startDate) {
        if (startDate == null || startDate.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(startDate);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }
}
