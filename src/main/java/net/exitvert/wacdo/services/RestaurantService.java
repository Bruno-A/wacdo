package net.exitvert.wacdo.services;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 */
@Service
@Transactional(readOnly = true)
public class RestaurantService {

    private static final int PAGE_SIZE = 10;

    private static final Logger LOGGER = LoggerFactory.getLogger(RestaurantService.class);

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

    /**
     * Returns every active restaurant, sorted by name.
     *
     * @return the active restaurants, sorted by name
     */
    public List<RestaurantSummary> findAll() {
        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.sortByName());

        return restaurantRepository.findAll(filters).stream()
                .map(RestaurantSummary::from)
                .toList();
    }

    /**
     * Returns the active restaurant of the given identifier.
     *
     * @param id identifier of the restaurant
     * @return the restaurant of the given identifier
     * @throws RestaurantNotFoundException when no active restaurant carries that identifier
     */
    public RestaurantDetail findById(Long id) {
        Restaurant restaurant = restaurantRepository.findById(id)
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(() -> new RestaurantNotFoundException(id));

        return RestaurantDetail.from(restaurant);
    }

    /**
     * Creates a restaurant.
     *
     * @param name       the name of the restaurant
     * @param address    the address of the restaurant
     * @param postalCode the postal code of the restaurant
     * @param city       the city of the restaurant
     * @return the created restaurant
     * @throws DuplicateRestaurantNameException when the name is already taken
     */
    @Transactional
    public RestaurantSummary create(String name, String address, String postalCode, String city) {
        String trimmedName = trim(name);
        checkNameIsFree(trimmedName, null);

        Restaurant restaurant = new Restaurant();
        restaurant.setName(trimmedName);
        restaurant.setAddress(trim(address));
        restaurant.setPostalCode(trim(postalCode));
        restaurant.setCity(trim(city));

        RestaurantSummary created = RestaurantSummary.from(restaurantRepository.save(restaurant));

        LOGGER.info("Restaurant created: {} in {}", restaurant.getName(), restaurant.getCity());

        return created;
    }

    /**
     * Updates a restaurant.
     *
     * @param id         identifier of the restaurant to update
     * @param name       the new name of the restaurant
     * @param address    the new address of the restaurant
     * @param postalCode the new postal code of the restaurant
     * @param city       the new city of the restaurant
     * @return the updated restaurant
     * @throws RestaurantNotFoundException      when no active restaurant carries that identifier
     * @throws DuplicateRestaurantNameException when the name is already taken
     */
    @Transactional
    public RestaurantSummary update(Long id, String name, String address, String postalCode, String city) {
        Restaurant restaurant = restaurantRepository.findById(id)
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(() -> new RestaurantNotFoundException(id));

        String trimmedName = trim(name);
        checkNameIsFree(trimmedName, id);

        restaurant.setName(trimmedName);
        restaurant.setAddress(trim(address));
        restaurant.setPostalCode(trim(postalCode));
        restaurant.setCity(trim(city));

        return RestaurantSummary.from(restaurantRepository.save(restaurant));
    }

    private void checkNameIsFree(String name, Long excludedId) {
        Specification<Restaurant> sameName = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.hasFoldedName(name));

        if (excludedId != null) {
            sameName = sameName.and(RestaurantSpecifications.idNot(excludedId));
        }

        if (restaurantRepository.exists(sameName)) {
            throw new DuplicateRestaurantNameException(name);
        }
    }

    private static String trim(String text) {
        return text == null ? "" : text.trim();
    }
}
