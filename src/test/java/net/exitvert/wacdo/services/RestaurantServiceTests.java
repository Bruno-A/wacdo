package net.exitvert.wacdo.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Restaurant;
import net.exitvert.wacdo.repositories.RestaurantRepository;

@SpringBootTest
@Transactional
class RestaurantServiceTests {

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Test
    void returnsTheActiveRestaurants() {
        Page<RestaurantSummary> results = restaurantService.search(null, null, null, 0);

        assertThat(results.getTotalElements()).isEqualTo(24);
        assertThat(namesOf(results)).isSorted()
                .contains("WacDO Aix-en-Provence - Cours Mirabeau", "WacDO Bordeaux - Lac", "WacDO Lille - Vieux-Lille");
    }

    @Test
    void splitsTheRestaurantsAcrossPages() {
        Page<RestaurantSummary> first = restaurantService.search(null, null, null, 0);
        Page<RestaurantSummary> second = restaurantService.search(null, null, null, 1);
        Page<RestaurantSummary> last = restaurantService.search(null, null, null, 2);

        assertThat(first.getTotalPages()).isEqualTo(3);
        assertThat(first.getContent()).hasSize(10);
        assertThat(second.getContent()).hasSize(10);
        assertThat(last.getContent()).hasSize(4);
    }

    @Test
    void neverRepeatsARestaurantAcrossPages() {
        List<String> names = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            names.addAll(namesOf(restaurantService.search(null, null, null, page)));
        }

        assertThat(names).hasSize(24).doesNotHaveDuplicates()
                .contains("WacDO Paris - Bastille");
    }

    @Test
    void ignoresBlankFilterCriteria() {
        Page<RestaurantSummary> results = restaurantService.search("", "  ", null, 0);

        assertThat(results.getTotalElements()).isEqualTo(24);
    }

    @Test
    void combinesTheFilterCriteria() {
        Page<RestaurantSummary> results = restaurantService.search("wacdo", "75011", "Paris", 0);

        assertThat(results.getContent()).extracting(RestaurantSummary::name).containsExactly("WacDO Paris - Bastille");
    }

    /**
     * A French user types "chateau" without the accent and still expects to find
     * "WacDO Angers - Château".
     */
    @Test
    void filtersOnNameIgnoringTheAccents() {
        Page<RestaurantSummary> results = restaurantService.search("chateau", null, null, 0);

        assertThat(results.getContent()).extracting(RestaurantSummary::name)
                .containsExactly("WacDO Angers - Château");
    }

    /**
     * A French user types "orleans" without the accent and still expects to find the restaurants
     * of Orléans.
     */
    @Test
    void filtersOnCityIgnoringTheAccents() {
        Page<RestaurantSummary> results = restaurantService.search(null, null, "orleans", 0);

        assertThat(results.getContent()).extracting(RestaurantSummary::city).containsExactly("Orléans");
    }

    /**
     * The listing is sorted the French way: "WacDO Éclair - Test" comes before
     * "WacDO Falaise - Test", although the accented character sorts after the others in the raw
     * comparison.
     */
    @Test
    void sortsTheRestaurantsByNameIgnoringTheAccents() {
        restaurantRepository.saveAndFlush(restaurant("WacDO Éclair - Test"));
        restaurantRepository.saveAndFlush(restaurant("WacDO Falaise - Test"));

        Page<RestaurantSummary> results = restaurantService.search(null, null, "Testville", 0);

        assertThat(results.getContent()).extracting(RestaurantSummary::name)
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
    void excludesTheSoftDeletedRestaurants() {
        Restaurant deleted = restaurantRepository.findAll().getFirst();
        deleted.setDeletedAt(LocalDateTime.now());
        restaurantRepository.saveAndFlush(deleted);

        Page<RestaurantSummary> results = restaurantService.search(null, null, null, 0);

        assertThat(results.getTotalElements()).isEqualTo(23);
        assertThat(results.getContent()).extracting(RestaurantSummary::name).doesNotContain(deleted.getName());
    }

    @Test
    void readsANegativePageNumberAsTheFirstPage() {
        Page<RestaurantSummary> results = restaurantService.search(null, null, null, -1);

        assertThat(results.getNumber()).isZero();
        assertThat(results.getContent()).hasSize(10);
    }

    private static List<String> namesOf(Page<RestaurantSummary> page) {
        return page.getContent().stream().map(RestaurantSummary::name).toList();
    }

    @Test
    void createsARestaurant() {
        RestaurantSummary created = restaurantService.create("  WacDO Test - Cas  ", " 1 Rue du Test ", " 75000 ",
                " Testville ");

        assertThat(created.id()).isNotNull();
        assertThat(created.name()).isEqualTo("WacDO Test - Cas");
        assertThat(created.address()).isEqualTo("1 Rue du Test");
        assertThat(created.postalCode()).isEqualTo("75000");
        assertThat(created.city()).isEqualTo("Testville");
    }

    /**
     * The technical timestamps are filled by the persistence layer.
     */
    @Test
    void createsARestaurantWithItsTechnicalTimestamps() {
        RestaurantSummary created = restaurantService.create("WacDO Test - Cas", "1 Rue du Test", "75000", "Testville");

        Restaurant saved = restaurantRepository.findById(created.id()).orElseThrow();

        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    /**
     * The name of a restaurant is unique, and the comparison ignores the case and the accents.
     */
    @Test
    void refusesToCreateARestaurantWhoseNameIsAlreadyTaken() {
        assertThatThrownBy(() -> restaurantService.create("wacdo lille - vieux-lille", "1 Rue du Test", "59000", "Lille"))
                .isInstanceOf(DuplicateRestaurantNameException.class)
                .hasMessageContaining("porte déjà le nom");
    }

    /**
     * The name of a restaurant is unique whatever the apostrophe it holds: the one written with
     * the ASCII apostrophe and the one written with the typographic one are the same name.
     */
    @Test
    void refusesToCreateARestaurantWhoseNameIsAlreadyTakenWithAnotherApostrophe() {
        assertThatThrownBy(() -> restaurantService.create("WacDO Lyon - Presqu’Île", "4 Place Bellecour", "69002",
                "Lyon"))
                .isInstanceOf(DuplicateRestaurantNameException.class)
                .hasMessageContaining("porte déjà le nom");
    }

    /**
     * A restaurant that is soft deleted does not hold its name any more: the name of a closed
     * establishment can be given to a new one.
     */
    @Test
    void allowsTheNameOfASoftDeletedRestaurant() {
        Restaurant deleted = restaurantRepository.findAll().getFirst();
        String name = deleted.getName();
        deleted.setDeletedAt(LocalDateTime.now());
        restaurantRepository.saveAndFlush(deleted);

        RestaurantSummary created = restaurantService.create(name, "1 Rue du Test", "75000", "Testville");

        assertThat(created.name()).isEqualTo(name);
    }

    /**
     * The restaurant keeps the values the administrator typed, without their surrounding
     * blanks.
     */
    @Test
    void updatesARestaurant() {
        Restaurant restaurant = restaurantRepository.findAll().getFirst();

        RestaurantSummary updated = restaurantService.update(restaurant.getId(), "  WacDO Test - Modifié  ",
                " 2 Rue du Test ", " 69002 ", " Testville ");

        assertThat(updated.name()).isEqualTo("WacDO Test - Modifié");
        assertThat(updated.address()).isEqualTo("2 Rue du Test");
        assertThat(updated.postalCode()).isEqualTo("69002");
        assertThat(updated.city()).isEqualTo("Testville");

        Restaurant saved = restaurantRepository.findById(restaurant.getId()).orElseThrow();
        assertThat(saved.getName()).isEqualTo("WacDO Test - Modifié");
    }

    /**
     * The technical update timestamp of the row is refreshed by the persistence layer.
     */
    @Test
    void refreshesTheUpdateTimestampOfTheRestaurant() {
        Restaurant restaurant = restaurantRepository.findAll().getFirst();
        LocalDateTime before = restaurant.getUpdatedAt();

        restaurantService.update(restaurant.getId(), restaurant.getName(), restaurant.getAddress(),
                restaurant.getPostalCode(), "Testville");
        // The update statement is sent when the persistence context is flushed.
        restaurantRepository.flush();

        Restaurant saved = restaurantRepository.findById(restaurant.getId()).orElseThrow();
        assertThat(saved.getUpdatedAt()).isAfter(before);
    }

    /**
     * A restaurant keeps its own name: editing it without touching the name is allowed.
     */
    @Test
    void letsARestaurantKeepItsOwnName() {
        Restaurant restaurant = restaurantRepository.findAll().getFirst();

        RestaurantSummary updated = restaurantService.update(restaurant.getId(), restaurant.getName(),
                restaurant.getAddress(), restaurant.getPostalCode(), restaurant.getCity());

        assertThat(updated.name()).isEqualTo(restaurant.getName());
    }

    /**
     * The name of a restaurant is unique, and the comparison ignores the case and the accents.
     */
    @Test
    void refusesToUpdateARestaurantWhoseNameIsAlreadyTaken() {
        Restaurant restaurant = restaurantRepository.findAll().getFirst();

        assertThatThrownBy(() -> restaurantService.update(restaurant.getId(), "wacdo lille - vieux-lille",
                "1 Rue du Test", "59000", "Lille"))
                .isInstanceOf(DuplicateRestaurantNameException.class)
                .hasMessageContaining("porte déjà le nom");
    }

    /**
     * A restaurant that does not exist has nothing to edit.
     */
    @Test
    void refusesToUpdateAnUnknownRestaurant() {
        assertThatThrownBy(() -> restaurantService.update(999L, "WacDO Test - Inconnu", "1 Rue du Test", "75000",
                "Testville"))
                .isInstanceOf(RestaurantNotFoundException.class);
    }

    /**
     * A restaurant that has left the network has no screen to edit either.
     */
    @Test
    void refusesToUpdateASoftDeletedRestaurant() {
        Restaurant deleted = restaurantRepository.findAll().getFirst();
        deleted.setDeletedAt(LocalDateTime.now());
        restaurantRepository.saveAndFlush(deleted);

        assertThatThrownBy(() -> restaurantService.update(deleted.getId(), "WacDO Test - Fermé",
                "1 Rue du Test", "75000", "Testville"))
                .isInstanceOf(RestaurantNotFoundException.class);
    }

    /**
     * The list of choices of the screens that need every restaurant: they are not paginated, and
     * the restaurants that have left the network are left aside.
     */
    @Test
    void returnsEveryActiveRestaurant() {
        Restaurant deleted = restaurantRepository.findAll().getFirst();
        deleted.setDeletedAt(LocalDateTime.now());
        restaurantRepository.saveAndFlush(deleted);

        List<RestaurantSummary> restaurants = restaurantService.findAll();

        assertThat(restaurants).hasSize(23);
        assertThat(restaurants).extracting(RestaurantSummary::name)
                .doesNotContain(deleted.getName());
        assertThat(restaurants).extracting(RestaurantSummary::name).isSorted();
    }

    /**
     * The detail screen shows the whole identity of a restaurant, its coordinates and its
     * technical timestamps.
     */
    @Test
    void returnsTheRestaurantOfTheGivenIdentifier() {
        Restaurant restaurant = restaurantRepository.findAll().getFirst();

        RestaurantDetail detail = restaurantService.findById(restaurant.getId());

        assertThat(detail.id()).isEqualTo(restaurant.getId());
        assertThat(detail.name()).isEqualTo(restaurant.getName());
        assertThat(detail.address()).isEqualTo(restaurant.getAddress());
        assertThat(detail.postalCode()).isEqualTo(restaurant.getPostalCode());
        assertThat(detail.city()).isEqualTo(restaurant.getCity());
        assertThat(detail.createdAt()).isEqualTo(restaurant.getCreatedAt());
        assertThat(detail.updatedAt()).isEqualTo(restaurant.getUpdatedAt());
        assertThat(detail.createdAt()).isNotNull();
        assertThat(detail.updatedAt()).isNotNull();
    }

    @Test
    void refusesARestaurantThatDoesNotExist() {
        assertThatThrownBy(() -> restaurantService.findById(9999L))
                .isInstanceOf(RestaurantNotFoundException.class)
                .hasMessageContaining("9999");
    }

    /**
     * A restaurant that is soft deleted has left the network: it has no screen any more.
     */
    @Test
    void refusesASoftDeletedRestaurant() {
        Restaurant deleted = restaurantRepository.findAll().getFirst();
        Long id = deleted.getId();
        deleted.setDeletedAt(LocalDateTime.now());
        restaurantRepository.saveAndFlush(deleted);

        assertThatThrownBy(() -> restaurantService.findById(id))
                .isInstanceOf(RestaurantNotFoundException.class);
    }
}
