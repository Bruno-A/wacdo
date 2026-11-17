package net.exitvert.wacdo.controllers;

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

import net.exitvert.wacdo.services.DuplicateJobPositionTitleException;
import net.exitvert.wacdo.services.JobPositionNotFoundException;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.JobPositionSummary;
import net.exitvert.wacdo.views.FilterPanel;

/**
 * HTTP entry points of the job position screens.
 *
 * <p>The controller only reads the request parameters and hands them over to the service. It
 * holds no business rule: which job positions are visible, how they are filtered and what a
 * valid title is are decided by {@link JobPositionService}.
 */
@Controller
public class JobPositionController {

    private final JobPositionService jobPositionService;

    /**
     * Builds the controller of the job position screens.
     *
     * @param jobPositionService the service holding the rules of the job positions
     */
    public JobPositionController(JobPositionService jobPositionService) {
        this.jobPositionService = jobPositionService;
    }

    /**
     * Displays the listing of the job positions, filtered and paginated.
     *
     * @param title searched in the title, ignored when blank
     * @param page  zero-based index of the requested page, negative values are read as the first
     *              page
     * @param model the model of the view
     * @return the name of the template of the listing
     */
    @GetMapping("/job-positions")
    public String list(@RequestParam(required = false) String title,
            @RequestParam(defaultValue = "0") int page, Model model) {

        Page<JobPositionSummary> results = jobPositionService.search(title, page);

        model.addAttribute("jobPositions", results.getContent());
        model.addAttribute("page", results.getNumber());
        model.addAttribute("totalPages", results.getTotalPages());
        model.addAttribute("totalElements", results.getTotalElements());
        model.addAttribute("panel", filterPanel(title));
        return "job-positions/list";
    }

    /**
     * Displays the form creating a job position.
     *
     * @param model the model of the view
     * @return the name of the template of the form
     */
    @GetMapping("/job-positions/new")
    public String creationForm(Model model) {
        return creationForm(new JobPositionForm(), model);
    }

    /**
     * Creates the job position described by the form.
     *
     * <p>The title has to be filled in and unique. When it is not, the form is displayed again
     * with the reason of the refusal, and the title the user typed is kept.
     *
     * @param form              the form the browser sent
     * @param bindingResult     the errors the validation found in the form
     * @param model             the model of the view
     * @param redirectAttributes the attributes carried to the listing after the creation
     * @return the name of the template of the form, or the redirect to the listing
     */
    @PostMapping("/job-positions")
    public String create(@Valid @ModelAttribute("form") JobPositionForm form,
            BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return creationForm(form, model);
        }

        JobPositionSummary created;

        try {
            created = jobPositionService.create(form.getTitle());
        } catch (DuplicateJobPositionTitleException exception) {
            bindingResult.rejectValue("title", "duplicate", exception.getMessage());
            return creationForm(form, model);
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "La fonction « " + created.title() + " » a été créée.");

        return "redirect:/job-positions";
    }

    /**
     * Displays the form editing a job position.
     *
     * @param id    the identifier of the job position to edit
     * @param model the model of the view
     * @return the name of the template of the form
     */
    @GetMapping("/job-positions/{id}/edit")
    public String editionForm(@PathVariable Long id, Model model) {
        JobPositionSummary jobPosition = jobPositionService.findById(id);

        return editionForm(id, new JobPositionForm(jobPosition.title()), model);
    }

    /**
     * Updates the job position described by the form.
     *
     * <p>The title has to be filled in and must not be taken by another job position. When it
     * is not, the form is displayed again with the reason of the refusal.
     *
     * @param id                the identifier of the job position to update
     * @param form              the form the browser sent
     * @param bindingResult     the errors the validation found in the form
     * @param model             the model of the view
     * @param redirectAttributes the attributes carried to the listing after the update
     * @return the name of the template of the form, or the redirect to the listing
     */
    @PostMapping("/job-positions/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") JobPositionForm form,
            BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return editionForm(id, form, model);
        }

        JobPositionSummary updated;

        try {
            updated = jobPositionService.update(id, form.getTitle());
        } catch (DuplicateJobPositionTitleException exception) {
            bindingResult.rejectValue("title", "duplicate", exception.getMessage());
            return editionForm(id, form, model);
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "La fonction « " + updated.title() + " » a été modifiée.");

        return "redirect:/job-positions";
    }

    /**
     * A job position that does not exist has no screen to display: the client is told that the
     * page it asked for does not exist.
     *
     * @return the name of the template of the error page
     */
    @ExceptionHandler(JobPositionNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String jobPositionNotFound() {
        return "error/404";
    }

    /**
     * Builds the filter panel from the criteria currently applied to the listing.
     *
     * @param title the criterion applied to the title
     * @return the panel the listing renders
     */
    private FilterPanel filterPanel(String title) {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("title", title);
        return new FilterPanel("/job-positions", criteria);
    }

    /**
     * The creation form, holding the title the user typed.
     *
     * @param form  the form of the job position being created
     * @param model the model of the view
     * @return the name of the template of the form
     */
    private String creationForm(JobPositionForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("editing", false);
        model.addAttribute("action", "/job-positions");
        return "job-positions/form";
    }

    /**
     * The edition form, holding the title the user typed.
     *
     * @param id    the identifier of the job position being edited
     * @param form  the form of the job position being edited
     * @param model the model of the view
     * @return the name of the template of the form
     */
    private String editionForm(Long id, JobPositionForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("editing", true);
        model.addAttribute("action", "/job-positions/" + id);
        return "job-positions/form";
    }
}
