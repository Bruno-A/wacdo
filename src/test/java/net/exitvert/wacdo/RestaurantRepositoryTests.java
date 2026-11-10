package net.exitvert.wacdo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import net.exitvert.wacdo.model.Restaurant;
import net.exitvert.wacdo.repository.RestaurantRepository;
import net.exitvert.wacdo.repository.RestaurantSpecifications;

@SpringBootTest
class RestaurantRepositoryTests {

	@Autowired
	RestaurantRepository restaurantRepository;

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
}
