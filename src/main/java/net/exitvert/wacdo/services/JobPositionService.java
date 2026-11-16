package net.exitvert.wacdo.services;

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
 * <p>This layer owns the rules of the domain: how the search criteria combine and how the
 * results are paginated. The controllers only translate an HTTP request into a call to this
 * service, and the repositories only talk to the database.
 */
@Service
@Transactional(readOnly = true)
public class JobPositionService {

    /** Number of job positions displayed on a single page of the list. */
    private static final int PAGE_SIZE = 10;

    private final JobPositionRepository jobPositionRepository;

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
     */
    public Page<JobPositionSummary> search(String title, int pageNumber) {
        Specification<JobPosition> filters = JobPositionSpecifications.sortByTitle()
                .and(JobPositionSpecifications.titleContains(title));

        PageRequest pageRequest = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE);

        return jobPositionRepository.findAll(filters, pageRequest).map(JobPositionSummary::from);
    }
}
