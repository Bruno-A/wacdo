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
 */
@Service
@Transactional(readOnly = true)
public class JobPositionService {

    private static final int PAGE_SIZE = 10;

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

    private void checkTitleIsFree(String title, Long excludedId) {
        Specification<JobPosition> sameTitle = JobPositionSpecifications.hasFoldedTitle(title);

        if (excludedId != null) {
            sameTitle = sameTitle.and(JobPositionSpecifications.idNot(excludedId));
        }

        if (jobPositionRepository.exists(sameTitle)) {
            throw new DuplicateJobPositionTitleException(title);
        }
    }

    private static String trim(String title) {
        return title == null ? "" : title.trim();
    }
}
