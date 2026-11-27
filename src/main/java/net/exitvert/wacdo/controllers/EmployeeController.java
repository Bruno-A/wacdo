package net.exitvert.wacdo.controllers;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

import net.exitvert.wacdo.services.DuplicateEmployeeEmailException;
import net.exitvert.wacdo.services.EmployeeService;
import net.exitvert.wacdo.services.EmployeeSummary;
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

    /**
     * Builds the controller of the collaborator screens.
     *
     * @param employeeService the service holding the rules of the collaborators
     */
    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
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
     * The creation form, holding the values the user typed.
     *
     * @param form  the form of the collaborator being created
     * @param model the model of the view
     * @return the name of the template of the form
     */
    private String creationForm(EmployeeForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("action", "/employees");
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
}
