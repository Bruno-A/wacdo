package net.exitvert.wacdo.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Restaurant;

@SpringBootTest
class RestaurantRepositoryTests {

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Test
    void demoDataIsSeededInDevelopment() {
        assertThat(restaurantRepository.count()).isEqualTo(24);
    }

    @Test
    void filtersOnCityAreCaseInsensitive() {
        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.cityContains("bordeaux"));

        assertThat(restaurantRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void filtersOnNameAndPostalCode() {
        Specification<Restaurant> byName = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.nameContains("bastille"));
        Specification<Restaurant> byPostalCode = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.postalCodeContains("59000"));

        assertThat(restaurantRepository.findAll(byName, PageRequest.of(0, 10))).hasSize(1);
        assertThat(restaurantRepository.findAll(byPostalCode, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    @Transactional
    void filtersOnPostalCodeIgnoringTheCase() {
        Restaurant restaurant = new Restaurant();
        restaurant.setName("WacDO Test - Cas");
        restaurant.setAddress("1 Rue du Test");
        restaurant.setPostalCode("AbC12");
        restaurant.setCity("Testville");
        restaurantRepository.saveAndFlush(restaurant);

        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.postalCodeContains("abc12"));

        assertThat(restaurantRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void treatsTheWildcardsOfASearchedValueAsLiteralCharacters() {
        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.nameContains("%"));

        assertThat(restaurantRepository.findAll(filters, PageRequest.of(0, 10))).isEmpty();
    }

    @Test
    void filtersOnNameIgnoringTheAccents() {
        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.nameContains("chateau"));

        assertThat(restaurantRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void filtersOnCityIgnoringTheAccents() {
        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.cityContains("orleans"));

        assertThat(restaurantRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    @Transactional
    void sortsByNameIgnoringTheAccents() {
        restaurantRepository.saveAndFlush(restaurant("WacDO Éclair - Test"));
        restaurantRepository.saveAndFlush(restaurant("WacDO Falaise - Test"));

        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.sortByName())
                .and(RestaurantSpecifications.cityContains("Testville"));

        assertThat(restaurantRepository.findAll(filters, PageRequest.of(0, 10)))
                .extracting(Restaurant::getName)
                .containsExactly("WacDO Éclair - Test", "WacDO Falaise - Test");
    }

    private static Restaurant restaurant(String name) {
        Restaurant restaurant = new Restaurant();
        restaurant.setName(name);
        restaurant.setAddress("1 Rue du Test");
        restaurant.setPostalCode("75000");
        restaurant.setCity("Testville");
        return restaurant;
    }

    @Test
    void findsTheRestaurantByFoldedName() {
        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.hasFoldedName("wacdo lille - vieux-lille"));

        assertThat(restaurantRepository.findAll(filters, PageRequest.of(0, 10)))
                .extracting(Restaurant::getName)
                .containsExactly("WacDO Lille - Vieux-Lille");
    }

    @Test
    void findsTheRestaurantWhicheverApostropheItsNameHolds() {
        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.hasFoldedName("wacdo lyon - presqu’île"));

        assertThat(restaurantRepository.findAll(filters, PageRequest.of(0, 10)))
                .extracting(Restaurant::getName)
                .containsExactly("WacDO Lyon - Presqu'Île");
    }

    @Test
    void leavesTheRestaurantOutOfTheSearchWhenItIsExcluded() {
        Restaurant restaurant = restaurantRepository.findAll().getFirst();
        Long id = restaurant.getId();

        Specification<Restaurant> filters = RestaurantSpecifications.notDeleted()
                .and(RestaurantSpecifications.hasFoldedName(restaurant.getName()))
                .and(RestaurantSpecifications.idNot(id));

        assertThat(restaurantRepository.findAll(filters, PageRequest.of(0, 10))).isEmpty();
    }
}
