package net.exitvert.wacdo.services;

/**
 * Raised when a restaurant is looked for and does not exist.
 */
public class RestaurantNotFoundException extends RuntimeException {

    /**
     * @param id the identifier of the restaurant that could not be found
     *
     */
    public RestaurantNotFoundException(Long id) {
        super("Aucun restaurant ne porte l’identifiant " + id);
    }
}
