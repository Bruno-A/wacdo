package net.exitvert.wacdo.controllers;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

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
