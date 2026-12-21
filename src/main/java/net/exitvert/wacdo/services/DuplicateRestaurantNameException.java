package net.exitvert.wacdo.services;

/**
 * Raised when a restaurant name is already taken by another active restaurant.
 */
public class DuplicateRestaurantNameException extends RuntimeException {

    /**
     * @param name the name that is already taken
     *
     */
    public DuplicateRestaurantNameException(String name) {
        super("Un restaurant porte déjà le nom « " + name + " ».");
    }
}
