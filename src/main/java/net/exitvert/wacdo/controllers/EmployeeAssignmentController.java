package net.exitvert.wacdo.controllers;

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
import net.exitvert.wacdo.services.ClosedAssignmentException;
import net.exitvert.wacdo.services.DuplicateAssignmentException;
import net.exitvert.wacdo.services.EditableAssignment;
import net.exitvert.wacdo.services.EndDateBeforeStartDateException;
import net.exitvert.wacdo.services.JobPositionNotFoundException;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.StartDateBeforeHireDateException;

/**
 * HTTP entry points of the screen that edits an assignment.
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

    /**
     * Builds the controller of the screen that edits an assignment.
     *
     * @param assignmentService the service holding the rules of the assignments
     * @param jobPositionService the service holding the rules of the job positions
     */
    public EmployeeAssignmentController(AssignmentService assignmentService, JobPositionService jobPositionService) {
        this.assignmentService = assignmentService;
        this.jobPositionService = jobPositionService;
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

        redirectAttributes.addFlashAttribute("successMessage", "L'affectation a été modifiée.");

        return "redirect:/employees/" + employeeId;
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
