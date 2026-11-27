package net.exitvert.wacdo.services;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.Employee;
import net.exitvert.wacdo.models.JobPosition;
import net.exitvert.wacdo.models.Restaurant;
import net.exitvert.wacdo.repositories.AssignmentRepository;
import net.exitvert.wacdo.repositories.AssignmentSpecifications;
import net.exitvert.wacdo.repositories.EmployeeRepository;
import net.exitvert.wacdo.repositories.JobPositionRepository;
import net.exitvert.wacdo.repositories.RestaurantRepository;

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

    private final RestaurantRepository restaurantRepository;

    private final EmployeeRepository employeeRepository;

    private final JobPositionRepository jobPositionRepository;

    /**
     * Builds the service holding the rules of the assignments.
     *
     * @param assignmentRepository the repository of the assignments
     * @param restaurantRepository  the repository of the restaurants
     * @param employeeRepository    the repository of the collaborators
     * @param jobPositionRepository the repository of the job positions
     */
    public AssignmentService(AssignmentRepository assignmentRepository, RestaurantRepository restaurantRepository,
            EmployeeRepository employeeRepository, JobPositionRepository jobPositionRepository) {
        this.assignmentRepository = assignmentRepository;
        this.restaurantRepository = restaurantRepository;
        this.employeeRepository = employeeRepository;
        this.jobPositionRepository = jobPositionRepository;
    }

    /**
     * Returns the assignments of the given collaborator.
     *
     * <p>They come in two: the assignments that are still running, sorted by their start date,
     * and the ones that ended, sorted by their end date — both the most recent one first. The
     * history is paginated, the current assignments are not.
     *
     * <p>The collaborator is the connected one: the connection already proves that he has not
     * left the company, so the assignments of the other collaborators are never queried.
     *
     * @param employeeId identifier of the collaborator
     * @param pageNumber zero-based index of the requested page of the history, negative values
     *                   are read as the first page
     * @return the assignments of the collaborator
     */
    public MyAssignments findMyAssignments(Long employeeId, int pageNumber) {

        Specification<Assignment> current = AssignmentSpecifications.forEmployee(employeeId)
                .and(AssignmentSpecifications.active())
                .and(AssignmentSpecifications.sortByStartDateDescending())
                .and(AssignmentSpecifications.withRestaurant());

        Specification<Assignment> history = AssignmentSpecifications.forEmployee(employeeId)
                .and(AssignmentSpecifications.past())
                .and(AssignmentSpecifications.sortByEndDateDescending())
                .and(AssignmentSpecifications.withRestaurant());

        PageRequest pageRequest = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE);

        List<MyAssignmentSummary> currentAssignments = assignmentRepository.findAll(current)
                .stream()
                .map(MyAssignmentSummary::from)
                .toList();

        Page<MyAssignmentSummary> historyAssignments = assignmentRepository.findAll(history, pageRequest)
                .map(MyAssignmentSummary::from);

        return new MyAssignments(currentAssignments, historyAssignments);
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

    /**
     * Creates the assignment of a collaborator to a job position in a restaurant.
     *
     * <p>The three rows the assignment points at have to exist: the restaurant and the
     * collaborator cannot be soft deleted, and the job position cannot be missing. The start
     * date is required, and it cannot precede the day the collaborator was hired.
     *
     * <p>A collaborator is in post in a restaurant once: a second assignment in the same
     * restaurant is refused. Only the assignments that are still running count, so a
     * collaborator who left the restaurant and came back is a rotation, and his history stays
     * valid.
     *
     * <p>A collaborator may hold several assignments at the same time, in different
     * restaurants: the application does not refuse a second one, and the administrator stays
     * free to organise the team the way he wants.
     *
     * @param restaurantId  identifier of the restaurant the collaborator joins
     * @param employeeId    identifier of the collaborator being assigned
     * @param jobPositionId identifier of the job position the collaborator takes
     * @param startDate     the day the collaborator joins the restaurant
     * @return the created assignment
     * @throws RestaurantNotFoundException      when no active restaurant carries that identifier
     * @throws EmployeeNotFoundException        when no active collaborator carries that identifier
     * @throws JobPositionNotFoundException     when no job position carries that identifier
     * @throws MissingStartDateException        when the assignment has no start date
     * @throws StartDateBeforeHireDateException when the assignment starts before the hire date
     * @throws DuplicateAssignmentException     when the collaborator is already in post there
     */
    @Transactional
    public AssignmentSummary create(Long restaurantId, Long employeeId, Long jobPositionId, LocalDate startDate) {

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(() -> new RestaurantNotFoundException(restaurantId));

        Employee employee = employeeRepository.findById(employeeId)
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        JobPosition jobPosition = jobPositionRepository.findById(jobPositionId)
                .orElseThrow(() -> new JobPositionNotFoundException(jobPositionId));

        checkStartDate(startDate, employee);

        checkEmployeeIsNotAlreadyInPost(restaurantId, employeeId, employee, restaurant);

        Assignment assignment = new Assignment();
        assignment.setRestaurant(restaurant);
        assignment.setEmployee(employee);
        assignment.setJobPosition(jobPosition);
        assignment.setStartDate(startDate);

        return AssignmentSummary.from(assignmentRepository.save(assignment));
    }

    /**
     * Checks that the collaborator is not already in post in the restaurant.
     *
     * <p>Only the assignments that are still running count: the ones that ended are the history
     * of the collaborator, and a rotation is a rotation.
     *
     * @param restaurantId identifier of the restaurant the collaborator joins
     * @param employeeId   identifier of the collaborator being assigned
     * @param employee     the collaborator being assigned
     * @param restaurant   the restaurant the collaborator joins
     * @throws DuplicateAssignmentException when the collaborator is already in post there
     */
    private void checkEmployeeIsNotAlreadyInPost(Long restaurantId, Long employeeId, Employee employee,
            Restaurant restaurant) {

        Specification<Assignment> alreadyInPost = AssignmentSpecifications.forRestaurant(restaurantId)
                .and(AssignmentSpecifications.forEmployee(employeeId))
                .and(AssignmentSpecifications.active());

        if (assignmentRepository.exists(alreadyInPost)) {
            throw new DuplicateAssignmentException(employee.getLastName() + " " + employee.getFirstName(),
                    restaurant.getName());
        }
    }

    /**
     * Checks that the assignment starts when the collaborator can be in post.
     *
     * <p>The start date is required, and it cannot precede the day the collaborator was hired:
     * he cannot be in a restaurant before joining the company.
     *
     * @param startDate the day the collaborator joins the restaurant
     * @param employee  the collaborator being assigned
     * @throws MissingStartDateException        when the assignment has no start date
     * @throws StartDateBeforeHireDateException when the assignment starts before the hire date
     */
    private void checkStartDate(LocalDate startDate, Employee employee) {
        if (startDate == null) {
            throw new MissingStartDateException();
        }

        if (startDate.isBefore(employee.getHireDate())) {
            throw new StartDateBeforeHireDateException(startDate,
                    employee.getLastName() + " " + employee.getFirstName(), employee.getHireDate());
        }
    }
}
