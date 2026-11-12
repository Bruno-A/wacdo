package net.exitvert.wacdo.services;

import static org.assertj.core.api.Assertions.assertThat;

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
    RestaurantService restaurantService;

    @Autowired
    RestaurantRepository restaurantRepository;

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
}
