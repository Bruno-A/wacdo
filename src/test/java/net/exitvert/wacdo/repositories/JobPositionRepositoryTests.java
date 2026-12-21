package net.exitvert.wacdo.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import net.exitvert.wacdo.models.JobPosition;

@SpringBootTest
class JobPositionRepositoryTests {

    @Autowired
    private JobPositionRepository jobPositionRepository;

    @Test
    void demoDataIsSeededInDevelopment() {
        assertThat(jobPositionRepository.count()).isEqualTo(3);
    }

    @Test
    void filtersOnTitleAreCaseInsensitive() {
        Specification<JobPosition> filters = JobPositionSpecifications.titleContains("manager");

        assertThat(jobPositionRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void filtersOnTitleMatchTheBeginning() {
        Specification<JobPosition> filters = JobPositionSpecifications.titleContains("équipier");

        assertThat(jobPositionRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void filtersOnTitleIgnoringTheAccents() {
        Specification<JobPosition> filters = JobPositionSpecifications.titleContains("equipier");

        assertThat(jobPositionRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void treatsTheWildcardsOfASearchedValueAsLiteralCharacters() {
        Specification<JobPosition> filters = JobPositionSpecifications.titleContains("%");

        assertThat(jobPositionRepository.findAll(filters, PageRequest.of(0, 10))).isEmpty();
    }

    @Test
    void findsTheJobPositionsWithTheSameTitleIgnoringTheCaseAndTheAccents() {
        Specification<JobPosition> filters = JobPositionSpecifications.hasFoldedTitle("equipier polyvalent");

        assertThat(jobPositionRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void tellsWhetherATitleIsAlreadyTaken() {
        Specification<JobPosition> filters = JobPositionSpecifications.hasFoldedTitle("MANAGER DE RESTAURANT");

        assertThat(jobPositionRepository.exists(filters)).isTrue();
    }

    @Test
    void tellsWhetherATitleIsFree() {
        Specification<JobPosition> filters = JobPositionSpecifications.hasFoldedTitle("Cuisinier");

        assertThat(jobPositionRepository.exists(filters)).isFalse();
    }

    @Test
    void excludesTheJobPositionItselfFromATitleSearch() {
        JobPosition jobPosition = jobPositionRepository.findAll().get(0);

        Specification<JobPosition> filters = JobPositionSpecifications.hasFoldedTitle(jobPosition.getTitle())
                .and(JobPositionSpecifications.idNot(jobPosition.getId()));

        assertThat(jobPositionRepository.findAll(filters, PageRequest.of(0, 10))).isEmpty();
    }
}
