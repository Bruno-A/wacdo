package net.exitvert.wacdo.web;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import net.exitvert.wacdo.service.RestaurantService;
import net.exitvert.wacdo.service.RestaurantSummary;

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

	public RestaurantController(RestaurantService restaurantService) {
		this.restaurantService = restaurantService;
	}

	@GetMapping("/restaurants")
	public String list(@RequestParam(required = false) String name,
			@RequestParam(required = false) String postalCode, @RequestParam(required = false) String city,
			@RequestParam(defaultValue = "0") int page, Model model) {

		Page<RestaurantSummary> results = restaurantService.search(name, postalCode, city, page);

		model.addAttribute("restaurants", results.getContent());
		model.addAttribute("page", results.getNumber());
		model.addAttribute("totalPages", results.getTotalPages());
		model.addAttribute("totalElements", results.getTotalElements());
		model.addAttribute("name", name);
		model.addAttribute("postalCode", postalCode);
		model.addAttribute("city", city);
		return "restaurants/list";
	}
}
