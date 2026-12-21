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

import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.AssignmentSummary;
import net.exitvert.wacdo.services.DuplicateRestaurantNameException;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.RestaurantDetail;
import net.exitvert.wacdo.services.RestaurantNotFoundException;
import net.exitvert.wacdo.services.RestaurantService;
import net.exitvert.wacdo.services.RestaurantSummary;
import net.exitvert.wacdo.views.FilterDates;
import net.exitvert.wacdo.views.FilterPanel;

/**
 * HTTP entry points of the restaurant screens.
 */
@Controller
public class RestaurantController {

    private final RestaurantService restaurantService;

    private final AssignmentService assignmentService;

    private final JobPositionService jobPositionService;

    /**
     * Builds the controller of the restaurant screens.
     *
     * @param restaurantService  the service holding the rules of the restaurants
     * @param assignmentService  the service holding the rules of the assignments
     * @param jobPositionService the service holding the rules of the job positions
     */
    public RestaurantController(RestaurantService restaurantService, AssignmentService assignmentService,
            JobPositionService jobPositionService) {
        this.restaurantService = restaurantService;
        this.assignmentService = assignmentService;
        this.jobPositionService = jobPositionService;
    }

    /**
     * Displays the listing of the restaurants, filtered and paginated.
     *
     * @param name       searched in the name, ignored when blank
     * @param postalCode searched in the postal code, ignored when blank
     * @param city       searched in the city, ignored when blank
     * @param page       zero-based index of the requested page, negative values are read as the
     *                   first page
     * @param model      the model of the view
     * @return the name of the template of the listing
     */
    @GetMapping("/restaurants")
    public String list(@RequestParam(required = false) String name,
            @RequestParam(required = false) String postalCode, @RequestParam(required = false) String city,
            @RequestParam(defaultValue = "0") int page, Model model) {

        Page<RestaurantSummary> results = restaurantService.search(name, postalCode, city, page);

        model.addAttribute("restaurants", results.getContent());
        model.addAttribute("page", results.getNumber());
        model.addAttribute("totalPages", results.getTotalPages());
        model.addAttribute("totalElements", results.getTotalElements());
        model.addAttribute("panel", filterPanel(name, postalCode, city));
        return "restaurants/list";
    }

    /**
     * Displays the detail of a restaurant, with the team in post.
     *
     * @param id           the identifier of the restaurant
     * @param employeeName searched in the name of the collaborators, ignored when blank
     * @param jobPosition  searched in the title of the job positions, ignored when blank
     * @param startDate    the date the assignment started on, ignored when blank
     * @param page         zero-based index of the requested page, negative values are read as the
     *                     first page
     * @param model        the model of the view
     * @return the name of the template of the detail
     */
    @GetMapping("/restaurants/{id}")
    public String detail(@PathVariable Long id, @RequestParam(required = false) String employeeName,
            @RequestParam(required = false) String jobPosition, @RequestParam(required = false) String startDate,
            @RequestParam(defaultValue = "0") int page, Model model) {

        model.addAttribute("restaurant", restaurantService.findById(id));

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(id, employeeName, jobPosition,
                FilterDates.parse(startDate), page);

        model.addAttribute("team", team.getContent());
        model.addAttribute("page", team.getNumber());
        model.addAttribute("totalPages", team.getTotalPages());
        model.addAttribute("totalElements", team.getTotalElements());
        model.addAttribute("panel", teamFilterPanel(id, employeeName, jobPosition, startDate));
        model.addAttribute("jobPositionTitles", jobPositionService.findAllTitles());
        return "restaurants/detail";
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
     * Displays the form creating a restaurant.
     *
     * @param model the model of the view
     * @return the name of the template of the form
     */
    @GetMapping("/restaurants/new")
    public String creationForm(Model model) {
        return creationForm(new RestaurantForm(), model);
    }

    /**
     * Creates the restaurant described by the form.
     *
     * @param form              the form the browser sent
     * @param bindingResult     the errors the validation found in the form
     * @param model             the model of the view
     * @param redirectAttributes the attributes carried to the listing after the creation
     * @return the name of the template of the form, or the redirect to the listing
     */
    @PostMapping("/restaurants")
    public String create(@Valid @ModelAttribute("form") RestaurantForm form,
            BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return creationForm(form, model);
        }

        RestaurantSummary created;

        try {
            created = restaurantService.create(form.getName(), form.getAddress(), form.getPostalCode(),
                    form.getCity());
        } catch (DuplicateRestaurantNameException exception) {
            bindingResult.rejectValue("name", "duplicate", exception.getMessage());
            return creationForm(form, model);
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "Le restaurant « " + created.name() + " » a été créé.");

        return "redirect:/restaurants";
    }

    private String creationForm(RestaurantForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("editing", false);
        model.addAttribute("action", "/restaurants");
        model.addAttribute("cancel", "/restaurants");
        return "restaurants/form";
    }

    /**
     * Displays the form editing a restaurant.
     *
     * @param id    the identifier of the restaurant to edit
     * @param model the model of the view
     * @return the name of the template of the form
     */
    @GetMapping("/restaurants/{id}/edit")
    public String editionForm(@PathVariable Long id, Model model) {
        RestaurantDetail restaurant = restaurantService.findById(id);

        return editionForm(id, new RestaurantForm(restaurant.name(), restaurant.address(), restaurant.postalCode(),
                restaurant.city()), model);
    }

    /**
     * Updates the restaurant described by the form.
     *
     * @param id                the identifier of the restaurant to update
     * @param form              the form the browser sent
     * @param bindingResult     the errors the validation found in the form
     * @param model             the model of the view
     * @param redirectAttributes the attributes carried to the restaurant after the update
     * @return the name of the template of the form, or the redirect to the restaurant
     */
    @PostMapping("/restaurants/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") RestaurantForm form,
            BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return editionForm(id, form, model);
        }

        RestaurantSummary updated;

        try {
            updated = restaurantService.update(id, form.getName(), form.getAddress(), form.getPostalCode(),
                    form.getCity());
        } catch (DuplicateRestaurantNameException exception) {
            bindingResult.rejectValue("name", "duplicate", exception.getMessage());
            return editionForm(id, form, model);
        }

        redirectAttributes.addFlashAttribute("successMessage",
                "Le restaurant « " + updated.name() + " » a été modifié.");

        return "redirect:/restaurants/" + id;
    }

    private String editionForm(Long id, RestaurantForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("editing", true);
        model.addAttribute("action", "/restaurants/" + id);
        model.addAttribute("cancel", "/restaurants/" + id);
        return "restaurants/form";
    }

    private FilterPanel filterPanel(String name, String postalCode, String city) {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("name", name);
        criteria.put("postalCode", postalCode);
        criteria.put("city", city);
        return new FilterPanel("/restaurants", criteria);
    }

    private FilterPanel teamFilterPanel(Long restaurantId, String employeeName, String jobPosition,
            String startDate) {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("employeeName", employeeName);
        criteria.put("jobPosition", jobPosition);
        criteria.put("startDate", startDate);
        return new FilterPanel("/restaurants/" + restaurantId, criteria);
    }
}
