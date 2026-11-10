package net.exitvert.wacdo.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.model.Restaurant;
import net.exitvert.wacdo.repository.RestaurantRepository;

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

		assertThat(results.getTotalElements()).isEqualTo(3);
		assertThat(results.getContent()).extracting(RestaurantSummary::name)
				.containsExactly("WacDO Bordeaux - Lac", "WacDO Lille - Vieux-Lille", "WacDO Paris - Bastille");
	}

	@Test
	void ignoresBlankFilterCriteria() {
		Page<RestaurantSummary> results = restaurantService.search("", "  ", null, 0);

		assertThat(results.getTotalElements()).isEqualTo(3);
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

		assertThat(results.getTotalElements()).isEqualTo(2);
		assertThat(results.getContent()).extracting(RestaurantSummary::name).doesNotContain(deleted.getName());
	}

	@Test
	void readsANegativePageNumberAsTheFirstPage() {
		Page<RestaurantSummary> results = restaurantService.search(null, null, null, -1);

		assertThat(results.getNumber()).isZero();
		assertThat(results.getContent()).hasSize(3);
	}
}
