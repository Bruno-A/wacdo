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

    /**
     * A French user types "equipier" without the accent and still expects to find
     * "Équipier polyvalent".
     */
    @Test
    void filtersOnTitleIgnoringTheAccents() {
        Specification<JobPosition> filters = JobPositionSpecifications.titleContains("equipier");

        assertThat(jobPositionRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    /**
     * A searched value is data, not a pattern: the wildcards it may contain have to be escaped,
     * otherwise a "%" would match every job position.
     */
    @Test
    void treatsTheWildcardsOfASearchedValueAsLiteralCharacters() {
        Specification<JobPosition> filters = JobPositionSpecifications.titleContains("%");

        assertThat(jobPositionRepository.findAll(filters, PageRequest.of(0, 10))).isEmpty();
    }

    /**
     * Two titles are the same when they differ neither by their case nor by their accents: a
     * user typing "equipier polyvalent" is naming "Équipier polyvalent".
     */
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

    /**
     * A job position has to be able to keep its own title while being edited.
     */
    @Test
    void excludesTheJobPositionItselfFromATitleSearch() {
        JobPosition jobPosition = jobPositionRepository.findAll().get(0);

        Specification<JobPosition> filters = JobPositionSpecifications.hasFoldedTitle(jobPosition.getTitle())
                .and(JobPositionSpecifications.idNot(jobPosition.getId()));

        assertThat(jobPositionRepository.findAll(filters, PageRequest.of(0, 10))).isEmpty();
    }
}
