package net.exitvert.wacdo.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Employee;
import net.exitvert.wacdo.repositories.EmployeeRepository;
import net.exitvert.wacdo.repositories.EmployeeSpecifications;

/**
 * Business logic of the collaborators.
 *
 * <p>This layer owns the rules of the domain: which collaborators are visible, how the search
 * criteria combine, and how the results are paginated. The controllers only translate an HTTP
 * request into a call to this service, and the repositories only talk to the database.
 */
@Service
@Transactional(readOnly = true)
public class EmployeeService {

    /** Number of collaborators displayed on a single page of the list. */
    private static final int PAGE_SIZE = 10;

    private final EmployeeRepository employeeRepository;

    /**
     * Builds the service holding the rules of the collaborators.
     *
     * @param employeeRepository the repository of the collaborators
     */
    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    /**
     * Returns the active collaborators matching the given criteria.
     *
     * <p>Only the collaborators that are not soft deleted are returned, and the criteria combine:
     * an empty criterion is ignored. The results are sorted by last name — the French way, the
     * case and the accents ignored — and paginated.
     *
     * @param lastName   searched in the last name, ignored when blank
     * @param firstName  searched in the first name, ignored when blank
     * @param email      searched in the email, ignored when blank
     * @param pageNumber zero-based index of the requested page, negative values are read as the
     *                   first page
     * @return the page of collaborators matching the criteria
     */
    public Page<EmployeeSummary> search(String lastName, String firstName, String email, int pageNumber) {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.sortByLastName())
                .and(EmployeeSpecifications.lastNameContains(lastName))
                .and(EmployeeSpecifications.firstNameContains(firstName))
                .and(EmployeeSpecifications.emailContains(email));

        PageRequest pageRequest = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE);

        return employeeRepository.findAll(filters, pageRequest).map(EmployeeSummary::from);
    }
}
