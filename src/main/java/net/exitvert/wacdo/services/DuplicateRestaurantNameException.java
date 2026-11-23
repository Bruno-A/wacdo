package net.exitvert.wacdo.services;

/**
 * Raised when a restaurant name is already taken by another active restaurant.
 *
 * <p>Two names are the same when they differ neither by their case nor by their accents: a
 * user typing "wacdo lille - vieux-lille" is naming "WacDO Lille - Vieux-Lille", and the
 * application has to tell him that the name is already taken rather than to store a second
 * row.
 *
 * <p>A restaurant that is soft deleted does not hold its name any more: the name of a closed
 * establishment can be given to a new one.
 */
public class DuplicateRestaurantNameException extends RuntimeException {

    /**
     * @param name the name that is already taken
     */
    public DuplicateRestaurantNameException(String name) {
        super("Un restaurant porte déjà le nom « " + name + " ».");
    }
}
