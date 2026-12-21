package net.exitvert.wacdo.services;

import net.exitvert.wacdo.models.Restaurant;

/**
 * Lightweight view of a restaurant handed over to the controllers.
 */
public record RestaurantSummary(Long id, String name, String address, String postalCode, String city) {

    /**
     * The view of a restaurant.
     *
     * @param restaurant the restaurant to read
     * @return the view of the restaurant
     */
    public static RestaurantSummary from(Restaurant restaurant) {
        return new RestaurantSummary(restaurant.getId(), restaurant.getName(), restaurant.getAddress(),
                restaurant.getPostalCode(), restaurant.getCity());
    }
}
