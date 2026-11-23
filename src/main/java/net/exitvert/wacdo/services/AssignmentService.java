package net.exitvert.wacdo.services;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.repositories.AssignmentRepository;
import net.exitvert.wacdo.repositories.AssignmentSpecifications;

/**
 * Business logic of the assignments.
 *
 * <p>This layer owns the rules of the domain: which assignments are still running, who is in
 * post, and how the criteria of the searches combine. The controllers only translate an HTTP
 * request into a call to this service, and the repositories only talk to the database.
 */
@Service
@Transactional(readOnly = true)
public class AssignmentService {

    /** Number of assignments displayed on a single page of a list. */
    private static final int PAGE_SIZE = 10;

    private final AssignmentRepository assignmentRepository;

    /**
     * Builds the service holding the rules of the assignments.
     *
     * @param assignmentRepository the repository of the assignments
     */
    public AssignmentService(AssignmentRepository assignmentRepository) {
        this.assignmentRepository = assignmentRepository;
    }

    /**
     * Returns the team in post of the given restaurant.
     *
     * <p>Only the assignments that are still running are returned — an assignment that ended is
     * a past one — and only the ones of a collaborator who has not left the company. The
     * criteria combine: an empty criterion is ignored. The results are sorted by the name of the
     * collaborator, the French way, and paginated.
     *
     * @param restaurantId  identifier of the restaurant
     * @param employeeName  searched in the name of the collaborator, ignored when blank
     * @param jobPosition   searched in the title of the job position, ignored when blank
     * @param startDate     the date the assignment started on, ignored when {@code null}
     * @param pageNumber    zero-based index of the requested page, negative values are read as the
     *                      first page
     * @return the page of the collaborators in post of the restaurant
     */
    public Page<AssignmentSummary> findActiveTeam(Long restaurantId, String employeeName, String jobPosition,
            LocalDate startDate, int pageNumber) {

        Specification<Assignment> filters = AssignmentSpecifications.forRestaurant(restaurantId)
                .and(AssignmentSpecifications.active())
                .and(AssignmentSpecifications.employeeNotDeleted())
                .and(AssignmentSpecifications.employeeNameContains(employeeName))
                .and(AssignmentSpecifications.jobPositionContains(jobPosition))
                .and(AssignmentSpecifications.startedOnOrAfter(startDate))
                .and(AssignmentSpecifications.sortByEmployeeName())
                .and(AssignmentSpecifications.withTeam());

        PageRequest pageRequest = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE);

        return assignmentRepository.findAll(filters, pageRequest).map(AssignmentSummary::from);
    }
}
