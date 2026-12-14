package net.exitvert.wacdo.services;

import java.util.List;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.JobPosition;
import net.exitvert.wacdo.repositories.JobPositionRepository;
import net.exitvert.wacdo.repositories.JobPositionSpecifications;

/**
 * Business logic of the job positions.
 *
 * <p>This layer owns the rules of the domain: how the search criteria combine, how the results
 * are paginated, and what a valid job position is. The controllers only translate an HTTP
 * request into a call to this service, and the repositories only talk to the database.
 *
 * <p>The titles of the job positions are cached: the three screens that filter on a function
 * read them, and they only change when a job position is created or renamed. The two writes
 * empty the cache, with {@code allEntries = true} — the default of Spring Framework 7 is
 * {@code false}, and it would evict the entry of the key built from the arguments of the write,
 * a key the cache never holds.
 */
@Service
@Transactional(readOnly = true)
public class JobPositionService {

    /** Number of job positions displayed on a single page of the list. */
    private static final int PAGE_SIZE = 10;

    /** The cache holding the titles of the job positions. */
    private static final String JOB_POSITION_TITLES_CACHE = "jobPositionTitles";

    private final JobPositionRepository jobPositionRepository;

    /**
     * Builds the service holding the rules of the job positions.
     *
     * @param jobPositionRepository the repository of the job positions
     */
    public JobPositionService(JobPositionRepository jobPositionRepository) {
        this.jobPositionRepository = jobPositionRepository;
    }

    /**
     * Returns the job positions matching the given criteria.
     *
     * <p>The criteria combine: an empty criterion is ignored. The results are sorted by title,
     * the French way — the case and the accents are ignored — and paginated.
     *
     * @param title      searched in the job position title, ignored when blank
     * @param pageNumber zero-based index of the requested page, negative values are read as the
     *                   first page
     * @return the page of job positions matching the criteria
     */
    public Page<JobPositionSummary> search(String title, int pageNumber) {
        Specification<JobPosition> filters = JobPositionSpecifications.sortByTitle()
                .and(JobPositionSpecifications.titleContains(title));

        PageRequest pageRequest = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE);

        return jobPositionRepository.findAll(filters, pageRequest).map(JobPositionSummary::from);
    }

    /**
     * Returns every job position, sorted by its title.
     *
     * <p>They are not paginated: the screen that needs them fills a list of choices, and it
     * needs them all.
     *
     * @return the job positions, sorted by title
     */
    public List<JobPositionSummary> findAll() {
        Specification<JobPosition> filters = JobPositionSpecifications.sortByTitle();

        return jobPositionRepository.findAll(filters).stream()
                .map(JobPositionSummary::from)
                .toList();
    }

    /**
     * Returns the title of every job position, sorted by title.
     *
     * <p>The filter panel of the assignments offers them as a list of choices: the administrator
     * picks the function the listing is filtered on, and the criterion is the title itself.
     *
     * <p>The list is cached: it is read by the three screens that filter on a function, and it
     * only changes when a job position is created or renamed. The cache is emptied by those two
     * writes, so that the list never shows a title the database does not hold any more.
     *
     * @return the titles of the job positions, sorted by title
     */
    @Cacheable(JOB_POSITION_TITLES_CACHE)
    public List<String> findAllTitles() {
        return findAll().stream()
                .map(JobPositionSummary::title)
                .toList();
    }

    /**
     * Returns the job position of the given identifier.
     *
     * @param id identifier of the job position
     * @return the job position of the given identifier
     * @throws JobPositionNotFoundException when no job position carries that identifier
     */
    public JobPositionSummary findById(Long id) {
        return JobPositionSummary.from(jobPositionRepository.findById(id)
                .orElseThrow(() -> new JobPositionNotFoundException(id)));
    }

    /**
     * Creates a job position.
     *
     * <p>The title is trimmed, and it has to be free: no other job position may carry the same
     * title, neither with another case nor with another accent.
     *
     * @param title the title of the job position
     * @return the created job position
     * @throws DuplicateJobPositionTitleException when the title is already taken
     */
    @CacheEvict(cacheNames = JOB_POSITION_TITLES_CACHE, allEntries = true)
    @Transactional
    public JobPositionSummary create(String title) {
        String trimmed = trim(title);
        checkTitleIsFree(trimmed, null);

        JobPosition jobPosition = new JobPosition();
        jobPosition.setTitle(trimmed);

        return JobPositionSummary.from(jobPositionRepository.save(jobPosition));
    }

    /**
     * Updates the title of a job position.
     *
     * <p>The title is trimmed, and it has to be free: the job position may keep its own title,
     * but no other job position may carry the same one. The technical update timestamp of the
     * row is refreshed by the persistence layer.
     *
     * @param id    identifier of the job position to update
     * @param title the new title
     * @return the updated job position
     * @throws JobPositionNotFoundException      when no job position carries that identifier
     * @throws DuplicateJobPositionTitleException when the title is already taken
     */
    @CacheEvict(cacheNames = JOB_POSITION_TITLES_CACHE, allEntries = true)
    @Transactional
    public JobPositionSummary update(Long id, String title) {
        JobPosition jobPosition = jobPositionRepository.findById(id)
                .orElseThrow(() -> new JobPositionNotFoundException(id));

        String trimmed = trim(title);
        checkTitleIsFree(trimmed, id);

        jobPosition.setTitle(trimmed);

        return JobPositionSummary.from(jobPositionRepository.save(jobPosition));
    }

    /**
     * Checks that no other job position carries the given title.
     *
     * @param title       the title to check, already trimmed
     * @param excludedId  the identifier of the job position allowed to carry that title, or
     *                    {@code null} when a new job position is being created
     */
    private void checkTitleIsFree(String title, Long excludedId) {
        Specification<JobPosition> sameTitle = JobPositionSpecifications.hasFoldedTitle(title);

        if (excludedId != null) {
            sameTitle = sameTitle.and(JobPositionSpecifications.idNot(excludedId));
        }

        if (jobPositionRepository.exists(sameTitle)) {
            throw new DuplicateJobPositionTitleException(title);
        }
    }

    /**
     * The title without its surrounding blanks, since a title is never padded.
     *
     * @param title the title to trim
     * @return the trimmed title, empty when the title is {@code null}
     */
    private static String trim(String title) {
        return title == null ? "" : title.trim();
    }
}
