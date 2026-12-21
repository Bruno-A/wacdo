package net.exitvert.wacdo.services;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.AssignmentState;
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
 */
@Service
@Transactional(readOnly = true)
public class AssignmentService {

    private static final int PAGE_SIZE = 10;

    private static final Logger LOGGER = LoggerFactory.getLogger(AssignmentService.class);

    private final AssignmentRepository assignmentRepository;

    private final RestaurantRepository restaurantRepository;

    private final EmployeeRepository employeeRepository;

    private final JobPositionRepository jobPositionRepository;

    private final Clock clock;

    /**
     * Builds the service holding the rules of the assignments.
     *
     * @param assignmentRepository the repository of the assignments
     * @param restaurantRepository  the repository of the restaurants
     * @param employeeRepository    the repository of the collaborators
     * @param jobPositionRepository the repository of the job positions
     * @param clock                 the clock the current day is read from
     */
    public AssignmentService(AssignmentRepository assignmentRepository, RestaurantRepository restaurantRepository,
            EmployeeRepository employeeRepository, JobPositionRepository jobPositionRepository, Clock clock) {
        this.assignmentRepository = assignmentRepository;
        this.restaurantRepository = restaurantRepository;
        this.employeeRepository = employeeRepository;
        this.jobPositionRepository = jobPositionRepository;
        this.clock = clock;
    }

    /**
     * Returns the assignments of the given collaborator.
     *
     * @param employeeId identifier of the collaborator
     * @param pageNumber zero-based index of the requested page of the history, negative values
     *                   are read as the first page
     * @return the assignments of the collaborator
     */
    public CollaboratorAssignments findMyAssignments(Long employeeId, int pageNumber) {
        return findCollaboratorAssignments(employeeId, null, null, pageNumber);
    }

    /**
     * Returns the assignments of the given collaborator, filtered.
     *
     * @param employeeId  identifier of the collaborator
     * @param jobPosition title of the chosen job position, ignored when blank
     * @param startDate   the date the assignment started on, ignored when {@code null}
     * @param pageNumber  zero-based index of the requested page of the history, negative values
     *                    are read as the first page
     * @return the assignments of the collaborator
     */
    public CollaboratorAssignments findCollaboratorAssignments(Long employeeId, String jobPosition,
            LocalDate startDate, int pageNumber) {

        LocalDate today = today();

        Specification<Assignment> criteria = AssignmentSpecifications.forEmployee(employeeId)
                .and(AssignmentSpecifications.jobPositionIs(jobPosition))
                .and(AssignmentSpecifications.startedOnOrAfter(startDate));

        Specification<Assignment> current = criteria
                .and(AssignmentSpecifications.onGoing(today))
                .and(AssignmentSpecifications.sortByStartDateDescending())
                .and(AssignmentSpecifications.withRestaurant());

        Specification<Assignment> planned = criteria
                .and(AssignmentSpecifications.planned(today))
                .and(AssignmentSpecifications.sortByStartDateDescending())
                .and(AssignmentSpecifications.withRestaurant());

        Specification<Assignment> history = criteria
                .and(AssignmentSpecifications.ended(today))
                .and(AssignmentSpecifications.sortByEndDateDescending())
                .and(AssignmentSpecifications.withRestaurant());

        PageRequest pageRequest = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE);

        List<CollaboratorAssignmentSummary> currentAssignments = assignmentRepository.findAll(current)
                .stream()
                .map(assignment -> CollaboratorAssignmentSummary.from(assignment, today))
                .toList();

        List<CollaboratorAssignmentSummary> plannedAssignments = assignmentRepository.findAll(planned)
                .stream()
                .map(assignment -> CollaboratorAssignmentSummary.from(assignment, today))
                .toList();

        Page<CollaboratorAssignmentSummary> historyAssignments = assignmentRepository.findAll(history, pageRequest)
                .map(assignment -> CollaboratorAssignmentSummary.from(assignment, today));

        return new CollaboratorAssignments(plannedAssignments, currentAssignments, historyAssignments);
    }

    /**
     * Returns the team of the given restaurant.
     *
     * @param restaurantId  identifier of the restaurant
     * @param employeeName  searched in the name of the collaborator, ignored when blank
     * @param jobPosition   title of the chosen job position, ignored when blank
     * @param startDate     the date the assignment started on, ignored when {@code null}
     * @param pageNumber    zero-based index of the requested page, negative values are read as the
     *                      first page
     * @return the page of the collaborators of the team of the restaurant
     */
    public Page<AssignmentSummary> findActiveTeam(Long restaurantId, String employeeName, String jobPosition,
            LocalDate startDate, int pageNumber) {

        LocalDate today = today();

        Specification<Assignment> filters = AssignmentSpecifications.forRestaurant(restaurantId)
                .and(AssignmentSpecifications.notEnded(today))
                .and(AssignmentSpecifications.employeeNotDeleted())
                .and(AssignmentSpecifications.employeeNameContains(employeeName))
                .and(AssignmentSpecifications.jobPositionIs(jobPosition))
                .and(AssignmentSpecifications.startedOnOrAfter(startDate))
                .and(AssignmentSpecifications.sortByEmployeeName())
                .and(AssignmentSpecifications.withTeam());

        PageRequest pageRequest = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE);

        return assignmentRepository.findAll(filters, pageRequest)
                .map(assignment -> AssignmentSummary.from(assignment, today));
    }

    /**
     * Returns the assignments of the whole network, filtered and paginated.
     *
     * @param employeeName searched in the name of the collaborator, ignored when blank
     * @param jobPosition title of the chosen job position, ignored when blank
     * @param startDate   the date the assignment started on, ignored when {@code null}
     * @param endDate     the date the assignment ended on, ignored when {@code null}
     * @param city        searched in the city of the restaurant, ignored when blank
     * @param restaurant  searched in the name of the restaurant, ignored when blank
     * @param pageNumber  zero-based index of the requested page, negative values are read as the
     *                    first page
     * @return the page of the assignments of the network
     */
    public Page<NetworkAssignmentSummary> findNetworkAssignments(String employeeName, String jobPosition,
            LocalDate startDate, LocalDate endDate, String city, String restaurant, int pageNumber) {

        Specification<Assignment> filters = AssignmentSpecifications.employeeNameContains(employeeName)
                .and(AssignmentSpecifications.jobPositionIs(jobPosition))
                .and(AssignmentSpecifications.startedOnOrAfter(startDate))
                .and(AssignmentSpecifications.endedOnOrBefore(endDate))
                .and(AssignmentSpecifications.cityContains(city))
                .and(AssignmentSpecifications.restaurantNameContains(restaurant))
                .and(AssignmentSpecifications.sortByStartDateDescendingThenId())
                .and(AssignmentSpecifications.withAllAssociations());

        PageRequest pageRequest = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE);

        return assignmentRepository.findAll(filters, pageRequest)
                .map(assignment -> NetworkAssignmentSummary.from(assignment, today()));
    }

    /**
     * Creates the assignment of a collaborator to a job position in a restaurant.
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
     * @throws DuplicateAssignmentException     when the collaborator already holds an assignment
     *                                         there on that period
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

        checkNoOverlap(restaurantId, employeeId, employee, restaurant, startDate, null, null);

        Assignment assignment = new Assignment();
        assignment.setRestaurant(restaurant);
        assignment.setEmployee(employee);
        assignment.setJobPosition(jobPosition);
        assignment.setStartDate(startDate);

        AssignmentSummary created = AssignmentSummary.from(assignmentRepository.save(assignment), today());

        LOGGER.info("Assignment created: {} joins {} as {} from {}", fullName(employee), restaurant.getName(),
                jobPosition.getTitle(), startDate);

        return created;
    }

    /**
     * Edits an assignment of a collaborator.
     *
     * @param employeeId    identifier of the collaborator the assignment belongs to
     * @param assignmentId  identifier of the assignment being edited
     * @param jobPositionId identifier of the job position the collaborator takes
     * @param startDate     the day the collaborator joined the restaurant
     * @param endDate       the day the collaborator left it, {@code null} when the assignment goes
     *                      on
     * @return the edited assignment
     * @throws AssignmentNotFoundException      when no assignment of that collaborator carries that
     *                                         identifier
     * @throws ClosedAssignmentException        when the assignment is over
     * @throws JobPositionNotFoundException     when no job position carries that identifier
     * @throws MissingStartDateException        when the assignment has no start date
     * @throws StartDateBeforeHireDateException when the assignment starts before the hire date
     * @throws EndDateBeforeStartDateException  when the assignment ends before it starts
     * @throws DuplicateAssignmentException     when the collaborator already holds an assignment
     *                                         there on that period
     */
    @Transactional
    public AssignmentSummary edit(Long employeeId, Long assignmentId, Long jobPositionId, LocalDate startDate,
            LocalDate endDate) {

        Assignment assignment = findEditableAssignment(employeeId, assignmentId);

        Employee employee = assignment.getEmployee();

        JobPosition jobPosition = jobPositionRepository.findById(jobPositionId)
                .orElseThrow(() -> new JobPositionNotFoundException(jobPositionId));

        checkStartDate(startDate, employee);

        checkEndDate(startDate, endDate);

        checkNoOverlap(assignment.getRestaurant().getId(), employeeId, employee, assignment.getRestaurant(),
                startDate, endDate, assignmentId);

        assignment.setJobPosition(jobPosition);
        assignment.setStartDate(startDate);
        assignment.setEndDate(endDate);

        return AssignmentSummary.from(assignmentRepository.save(assignment), today());
    }

    /**
     * Returns the assignment of a collaborator, for the screen that edits it.
     *
     * @param employeeId   identifier of the collaborator the assignment belongs to
     * @param assignmentId identifier of the assignment
     * @return the assignment to edit
     * @throws AssignmentNotFoundException when no assignment of that collaborator carries that
     *                                     identifier
     * @throws ClosedAssignmentException   when the assignment is over
     */
    public EditableAssignment findEditable(Long employeeId, Long assignmentId) {
        return EditableAssignment.from(findEditableAssignment(employeeId, assignmentId), today());
    }

    private Assignment findEditableAssignment(Long employeeId, Long assignmentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .filter(candidate -> candidate.getEmployee().getId().equals(employeeId))
                .orElseThrow(() -> new AssignmentNotFoundException(assignmentId));

        if (assignment.stateOn(today()) == AssignmentState.ENDED) {
            throw new ClosedAssignmentException(assignment.getEmployee().getLastName() + " "
                    + assignment.getEmployee().getFirstName(), assignment.getRestaurant().getName());
        }

        return assignment;
    }

    private void checkNoOverlap(Long restaurantId, Long employeeId, Employee employee, Restaurant restaurant,
            LocalDate startDate, LocalDate endDate, Long excludedId) {

        Specification<Assignment> overlapping = AssignmentSpecifications.forRestaurant(restaurantId)
                .and(AssignmentSpecifications.forEmployee(employeeId))
                .and(AssignmentSpecifications.overlapping(startDate, endDate));

        if (excludedId != null) {
            overlapping = overlapping.and(AssignmentSpecifications.idNot(excludedId));
        }

        if (assignmentRepository.exists(overlapping)) {
            LOGGER.warn("Assignment refused: {} already holds an assignment in {} on that period",
                    fullName(employee), restaurant.getName());

            throw new DuplicateAssignmentException(fullName(employee), restaurant.getName());
        }
    }

    private void checkStartDate(LocalDate startDate, Employee employee) {
        if (startDate == null) {
            throw new MissingStartDateException();
        }

        if (startDate.isBefore(employee.getHireDate())) {
            throw new StartDateBeforeHireDateException(startDate,
                    employee.getLastName() + " " + employee.getFirstName(), employee.getHireDate());
        }
    }

    private void checkEndDate(LocalDate startDate, LocalDate endDate) {
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new EndDateBeforeStartDateException(startDate, endDate);
        }
    }

    private String fullName(Employee employee) {
        return employee.getLastName() + " " + employee.getFirstName();
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
