package net.exitvert.wacdo.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Restaurant;
import net.exitvert.wacdo.repositories.RestaurantRepository;
import net.exitvert.wacdo.repositories.RestaurantSpecifications;

/**
 * Business logic of the restaurants.
 *
 * <p>This layer owns the rules of the domain: which restaurants are visible, how the search
 * criteria combine, and how the results are paginated. The controllers only translate an HTTP
 * request into a call to this service, and the repositories only talk to the database.
 */
@Service
@Transactional(readOnly = true)
public class RestaurantService {

    /** Number of restaurants displayed on a single page of the list. */
    private static final int PAGE_SIZE = 10;

    private final RestaurantRepository restaurantRepository;

    /**
     * Builds the service holding the rules of the restaurants.
     *
     * @param restaurantRepository the repository of the restaurants
     */
    public RestaurantService(RestaurantRepository restaurantRepository) {
        this.restaurantRepository = restaurantRepository;
    }

    /**
     * Returns the active restaurants matching the given criteria.
     *
     * <p>Only the restaurants that are not soft deleted are returned, and the criteria combine:
     * an empty criterion is ignored. The results are sorted by name — the French way, the case
     * and the accents ignored — and paginated.
     *
     * @param name        searched in the restaurant name, ignored when blank
     * @param postalCode  searched in the postal code, ignored when blank
     * @param city        searched in the city, ignored when blank
     * @param pageNumber  zero-based index of the requested page, negative values are read as the
     *                    first page
     * @return the page of restaurants matching the criteria
     */
    public Page<RestaurantSummary> search(String name, String postalCode, String city, int pageNumber) {
        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.sortByName())
                .and(RestaurantSpecifications.nameContains(name))
                .and(RestaurantSpecifications.postalCodeContains(postalCode))
                .and(RestaurantSpecifications.cityContains(city));

        PageRequest pageRequest = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE);

        return restaurantRepository.findAll(filters, pageRequest).map(RestaurantSummary::from);
    }
}
