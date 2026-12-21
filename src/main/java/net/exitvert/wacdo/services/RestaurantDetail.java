package net.exitvert.wacdo.services;

import java.time.LocalDateTime;

import net.exitvert.wacdo.models.Restaurant;

/**
 * The read model of the restaurant detail screen.
 */
public record RestaurantDetail(Long id, String name, String address, String postalCode, String city,
        LocalDateTime createdAt, LocalDateTime updatedAt) {

    /**
     * The view of a restaurant.
     *
     * @param restaurant the restaurant to read
     * @return the view of the restaurant
     */
    public static RestaurantDetail from(Restaurant restaurant) {
        return new RestaurantDetail(restaurant.getId(), restaurant.getName(), restaurant.getAddress(),
                restaurant.getPostalCode(), restaurant.getCity(), restaurant.getCreatedAt(),
                restaurant.getUpdatedAt());
    }
}
