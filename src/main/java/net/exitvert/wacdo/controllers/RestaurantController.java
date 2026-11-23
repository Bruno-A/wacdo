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

import net.exitvert.wacdo.services.DuplicateRestaurantNameException;
import net.exitvert.wacdo.services.RestaurantDetail;
import net.exitvert.wacdo.services.RestaurantNotFoundException;
import net.exitvert.wacdo.services.RestaurantService;
import net.exitvert.wacdo.services.RestaurantSummary;
import net.exitvert.wacdo.views.FilterPanel;

/**
 * HTTP entry points of the restaurant screens.
 *
 * <p>The controller only reads the request parameters and hands them over to the service. It
 * holds no business rule: which restaurants are visible and how they are filtered is decided by
 * {@link RestaurantService}.
 */
@Controller
public class RestaurantController {

    private final RestaurantService restaurantService;

    /**
     * Builds the controller of the restaurant screens.
     *
     * @param restaurantService the service holding the rules of the restaurants
     */
    public RestaurantController(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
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
     * Displays the detail of a restaurant.
     *
     * @param id    the identifier of the restaurant
     * @param model the model of the view
     * @return the name of the template of the detail
     */
    @GetMapping("/restaurants/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("restaurant", restaurantService.findById(id));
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
     * <p>The name, the address, the postal code and the city have to be filled in, and the name
     * has to be free. When it is not, the form is displayed again with the reason of the
     * refusal, and the values the user typed are kept.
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

    /**
     * The creation form, holding the values the user typed.
     *
     * @param form  the form of the restaurant being created
     * @param model the model of the view
     * @return the name of the template of the form
     */
    private String creationForm(RestaurantForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("action", "/restaurants");
        return "restaurants/form";
    }

    /**
     * Builds the filter panel from the criteria currently applied to the listing.
     *
     * @param name       the criterion applied to the name
     * @param postalCode the criterion applied to the postal code
     * @param city       the criterion applied to the city
     * @return the panel the listing renders
     */
    private FilterPanel filterPanel(String name, String postalCode, String city) {
        Map<String, String> criteria = new LinkedHashMap<>();
        criteria.put("name", name);
        criteria.put("postalCode", postalCode);
        criteria.put("city", city);
        return new FilterPanel("/restaurants", criteria);
    }
}
