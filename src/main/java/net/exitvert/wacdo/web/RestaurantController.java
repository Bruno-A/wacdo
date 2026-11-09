package net.exitvert.wacdo.web;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import net.exitvert.wacdo.model.Restaurant;
import net.exitvert.wacdo.repository.RestaurantRepository;
import net.exitvert.wacdo.repository.RestaurantSpecifications;

@Controller
public class RestaurantController {

	private static final int PAGE_SIZE = 10;

	private final RestaurantRepository restaurantRepository;

	public RestaurantController(RestaurantRepository restaurantRepository) {
		this.restaurantRepository = restaurantRepository;
	}

	@GetMapping("/restaurants")
	public String list(@RequestParam(required = false) String name,
			@RequestParam(required = false) String postalCode, @RequestParam(required = false) String city,
			@RequestParam(defaultValue = "0") int page, Model model) {

		Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
				.and(RestaurantSpecifications.nameContains(name))
				.and(RestaurantSpecifications.postalCodeContains(postalCode))
				.and(RestaurantSpecifications.cityContains(city));

		Page<Restaurant> results = restaurantRepository.findAll(filters,
				PageRequest.of(page, PAGE_SIZE, Sort.by("name").ascending()));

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
