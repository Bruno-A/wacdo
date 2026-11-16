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
    JobPositionRepository jobPositionRepository;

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
}
