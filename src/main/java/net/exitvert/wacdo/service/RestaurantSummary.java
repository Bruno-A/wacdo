package net.exitvert.wacdo.service;

import net.exitvert.wacdo.model.Restaurant;

/**
 * Lightweight view of a restaurant handed over to the controllers.
 *
 * <p>Working with a dedicated read model keeps the templates away from the JPA entities, so
 * that a change in the persistence model does not ripple through the user interface, and so
 * that only the data actually displayed is loaded.
 */
public record RestaurantSummary(Long id, String name, String address, String postalCode, String city) {

	public static RestaurantSummary from(Restaurant restaurant) {
		return new RestaurantSummary(restaurant.getId(), restaurant.getName(), restaurant.getAddress(),
				restaurant.getPostalCode(), restaurant.getCity());
	}
}
