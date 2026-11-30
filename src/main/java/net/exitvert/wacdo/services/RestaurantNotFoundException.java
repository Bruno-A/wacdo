package net.exitvert.wacdo.services;

/**
 * Raised when a restaurant is looked for and does not exist.
 *
 * <p>It is a business failure, not an HTTP concern: the service raises it, and the controller
 * decides what an HTTP client should receive.
 */
public class RestaurantNotFoundException extends RuntimeException {

    private final Long id;

    /**
     * @param id the identifier of the restaurant that could not be found
     */
    public RestaurantNotFoundException(Long id) {
        super("Aucun restaurant ne porte l’identifiant " + id);
        this.id = id;
    }

    /**
     * The identifier of the restaurant that could not be found.
     *
     * @return the identifier of the restaurant that could not be found
     */
    public Long getId() {
        return id;
    }
}
