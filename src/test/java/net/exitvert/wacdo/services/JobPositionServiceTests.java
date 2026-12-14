package net.exitvert.wacdo.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.repositories.JobPositionRepository;

@SpringBootTest
@Transactional
class JobPositionServiceTests {

    @Autowired
    private JobPositionService jobPositionService;

    @Autowired
    private JobPositionRepository jobPositionRepository;

    @Autowired
    private CacheManager cacheManager;

    /**
     * The cache does not follow the rollback of the transaction of the test: a job position
     * created by a test is gone from the database at the end of it, but the list of the titles
     * would keep it. The caches are emptied before every test, so that the tests read the
     * database and nothing else.
     */
    @BeforeEach
    void clearTheCaches() {
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
    }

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

    /**
     * The list of choices of the assignment screen holds every job position, sorted by its
     * title.
     */
    @Test
    void returnsEveryJobPositionForTheChoiceList() {
        List<JobPositionSummary> positions = jobPositionService.findAll();

        assertThat(positions).hasSize(3);
        assertThat(positions).extracting(JobPositionSummary::title)
                .containsExactly("Équipier polyvalent", "Manager de Restaurant", "Responsable de Quart");
    }

    /**
     * The filter panel of the assignments offers the titles of the functions: the criterion it
     * carries is the title itself.
     */
    @Test
    void returnsTheTitlesOfTheJobPositionsForTheFilterPanel() {
        List<String> titles = jobPositionService.findAllTitles();

        assertThat(titles).containsExactly("Équipier polyvalent", "Manager de Restaurant", "Responsable de Quart");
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

    @Test
    void findsAJobPositionByItsIdentifier() {
        JobPositionSummary jobPosition = jobPositionWithTitle("Équipier polyvalent");

        assertThat(jobPositionService.findById(jobPosition.id()).title()).isEqualTo("Équipier polyvalent");
    }

    @Test
    void refusesToFindAnUnknownJobPosition() {
        assertThatThrownBy(() -> jobPositionService.findById(9999L))
                .isInstanceOf(JobPositionNotFoundException.class);
    }

    @Test
    void createsAJobPosition() {
        JobPositionSummary created = jobPositionService.create("Cuisinier");

        assertThat(created.id()).isNotNull();
        assertThat(created.title()).isEqualTo("Cuisinier");
        assertThat(jobPositionService.search("cuisinier", 0).getContent())
                .extracting(JobPositionSummary::title)
                .containsExactly("Cuisinier");
    }

    /**
     * A title is never padded: the surrounding blanks are not part of it.
     */
    @Test
    void trimsTheTitleOfACreatedJobPosition() {
        JobPositionSummary created = jobPositionService.create("  Chef de rang  ");

        assertThat(created.title()).isEqualTo("Chef de rang");
    }

    @Test
    void refusesToCreateAJobPositionWhoseTitleIsAlreadyTaken() {
        assertThatThrownBy(() -> jobPositionService.create("Manager de Restaurant"))
                .isInstanceOf(DuplicateJobPositionTitleException.class);
    }

    /**
     * Two titles are the same when they differ neither by their case nor by their accents.
     */
    @Test
    void refusesToCreateAJobPositionWhoseTitleOnlyDiffersByItsCaseOrItsAccents() {
        assertThatThrownBy(() -> jobPositionService.create("manager de restaurant"))
                .isInstanceOf(DuplicateJobPositionTitleException.class);

        assertThatThrownBy(() -> jobPositionService.create("equipier polyvalent"))
                .isInstanceOf(DuplicateJobPositionTitleException.class);
    }

    @Test
    void updatesTheTitleOfAJobPosition() {
        JobPositionSummary jobPosition = jobPositionWithTitle("Équipier polyvalent");

        JobPositionSummary updated = jobPositionService.update(jobPosition.id(), "Employé polyvalent");

        assertThat(updated.title()).isEqualTo("Employé polyvalent");
        assertThat(jobPositionRepository.findById(jobPosition.id()).orElseThrow().getTitle())
                .isEqualTo("Employé polyvalent");
    }

    /**
     * A job position may keep its own title while being edited.
     */
    @Test
    void letsAJobPositionKeepItsOwnTitle() {
        JobPositionSummary jobPosition = jobPositionWithTitle("Équipier polyvalent");

        JobPositionSummary updated = jobPositionService.update(jobPosition.id(), "Équipier polyvalent");

        assertThat(updated.title()).isEqualTo("Équipier polyvalent");
    }

    @Test
    void refusesToUpdateAJobPositionToTheTitleOfAnotherOne() {
        JobPositionSummary jobPosition = jobPositionWithTitle("Équipier polyvalent");

        assertThatThrownBy(() -> jobPositionService.update(jobPosition.id(), "Manager de Restaurant"))
                .isInstanceOf(DuplicateJobPositionTitleException.class);
    }

    /**
     * The title of another job position is taken even when it differs by its accents only.
     */
    @Test
    void refusesToUpdateAJobPositionToTheAccentedTitleOfAnotherOne() {
        JobPositionSummary jobPosition = jobPositionWithTitle("Équipier polyvalent");

        assertThatThrownBy(() -> jobPositionService.update(jobPosition.id(), "manager de restaurant"))
                .isInstanceOf(DuplicateJobPositionTitleException.class);
    }

    @Test
    void refusesToUpdateAnUnknownJobPosition() {
        assertThatThrownBy(() -> jobPositionService.update(9999L, "Cuisinier"))
                .isInstanceOf(JobPositionNotFoundException.class);
    }

    /**
     * The acceptance criteria ask for the update timestamp to be refreshed when a job position
     * is edited.
     */
    @Test
    void refreshesTheUpdateTimestampWhenAJobPositionIsEdited() throws InterruptedException {
        JobPositionSummary created = jobPositionService.create("Timbreuse");
        jobPositionRepository.flush();

        LocalDateTime before = jobPositionRepository.findById(created.id()).orElseThrow().getUpdatedAt();

        Thread.sleep(10);

        jobPositionService.update(created.id(), "Timbreuse polyvalente");
        jobPositionRepository.flush();

        LocalDateTime after = jobPositionRepository.findById(created.id()).orElseThrow().getUpdatedAt();

        assertThat(after).isAfter(before);
    }

    private JobPositionSummary jobPositionWithTitle(String title) {
        return jobPositionService.search(title, 0).getContent().get(0);
    }

    private static List<String> titlesOf(Page<JobPositionSummary> page) {
        return page.getContent().stream().map(JobPositionSummary::title).toList();
    }
}
