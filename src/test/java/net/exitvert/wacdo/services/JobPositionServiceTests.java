package net.exitvert.wacdo.services;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class JobPositionServiceTests {

    @Autowired
    JobPositionService jobPositionService;

    /**
     * The listing is sorted the French way: "Équipier polyvalent" comes before "Manager de
     * Restaurant", although the accented character sorts after the others in the raw comparison.
     */
    @Test
    void returnsTheJobPositionsSortedByTitleIgnoringTheAccents() {
        Page<JobPositionSummary> results = jobPositionService.search(null, 0);

        assertThat(results.getTotalElements()).isEqualTo(3);
        assertThat(titlesOf(results))
                .containsExactly("Équipier polyvalent", "Manager de Restaurant", "Responsable de Quart");
    }

    @Test
    void splitsTheJobPositionsAcrossPages() {
        Page<JobPositionSummary> first = jobPositionService.search(null, 0);

        assertThat(first.getTotalPages()).isEqualTo(1);
        assertThat(first.getContent()).hasSize(3);
    }

    @Test
    void returnsNoDuplicateOnTheLastPage() {
        Page<JobPositionSummary> last = jobPositionService.search(null, 1);

        assertThat(last.getContent()).isEmpty();
        assertThat(titlesOf(last)).doesNotHaveDuplicates();
    }

    @Test
    void ignoresBlankFilterCriteria() {
        Page<JobPositionSummary> results = jobPositionService.search("  ", 0);

        assertThat(results.getTotalElements()).isEqualTo(3);
    }

    @Test
    void filtersOnTitle() {
        Page<JobPositionSummary> results = jobPositionService.search("responsable", 0);

        assertThat(results.getContent()).extracting(JobPositionSummary::title)
                .containsExactly("Responsable de Quart");
    }

    /**
     * A French user types "equipier" without the accent and still expects to find
     * "Équipier polyvalent".
     */
    @Test
    void filtersOnTitleIgnoringTheAccents() {
        Page<JobPositionSummary> results = jobPositionService.search("equipier", 0);

        assertThat(results.getContent()).extracting(JobPositionSummary::title)
                .containsExactly("Équipier polyvalent");
    }

    @Test
    void readsANegativePageNumberAsTheFirstPage() {
        Page<JobPositionSummary> results = jobPositionService.search(null, -1);

        assertThat(results.getNumber()).isZero();
        assertThat(results.getContent()).hasSize(3);
    }

    private static List<String> titlesOf(Page<JobPositionSummary> page) {
        return page.getContent().stream().map(JobPositionSummary::title).toList();
    }
}
