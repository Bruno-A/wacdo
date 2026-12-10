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
 *
 * <p>This layer owns the rules of the domain: which assignments are running, who is in post, and
 * how the criteria of the searches combine. The controllers only translate an HTTP request into a
 * call to this service, and the repositories only talk to the database.
 *
 * <p>An assignment is a period, and its state is derived from its two dates and from the day it
 * is read on: an assignment that has not started yet is planned, one that is over is ended, and
 * one that covers the day is running. The current day comes from the clock of the application, so
 * that every screen reads the same day.
 */
@Service
@Transactional(readOnly = true)
public class AssignmentService {

    /** Number of assignments displayed on a single page of a list. */
    private static final int PAGE_SIZE = 10;

    /** The log of the business events: the assignments that are created and the ones refused. */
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
     * <p>They come in three: the ones that are running, sorted by their start date, the ones that
     * have not started yet, sorted by their start date too, and the ones that are over, sorted by
     * their end date — the two most recent ones first. The history is paginated, the other two
     * are not.
     *
     * <p>The collaborator is the connected one: the connection already proves that he has not
     * left the company, so the assignments of the other collaborators are never queried.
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
     * <p>They come in three: the ones that are running, the ones that have not started yet, and
     * the ones that are over, which are the history of the collaborator. The history is
     * paginated, the other two are not.
     *
     * <p>The criteria combine: an empty criterion is ignored. The job position is the one the
     * administrator picked in the panel, and it is compared to the title of the position,
     * ignoring the case and the accents, and the start date is the day the
     * assignment started on or after — the same filter as the one of the team of a restaurant.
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
     * <p>The team holds the assignments that are not over: the ones that are running, and the ones
     * that have not started yet — an administrator prepares a rotation in advance, and the
     * collaborator who is coming is part of the team. Only the assignments of a collaborator who
     * has not left the company are returned. The criteria combine: an empty criterion is ignored.
     * The results are sorted by the name of the collaborator, the French way, and paginated.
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
     * <p>Every assignment is returned, whatever its state: the ones that have not started yet,
     * the ones that are running and the ones that are over. The view is transversal: it reads
     * the human resources of every restaurant of the chain at once.
     *
     * <p>The criteria combine: an empty criterion is ignored. The collaborator, the city and the
     * restaurant are searched as texts, ignoring the case and the accents. The job position is
     * the one the administrator picked in the panel, and it is compared to the title of the
     * position, ignoring the case and the accents as well. The two dates bound the period: the
     * assignment started on the given day or later, and it ended on the given day or before. An
     * assignment without an end date has not ended yet, and the end date criterion leaves it out.
     *
     * <p>The assignments of a collaborator or of a restaurant that has left the company stay
     * visible: they are the history of the network.
     *
     * <p>The results are sorted by their start date, the most recent one first, and the
     * identifier breaks the ties, so that a row never changes from one page to the next.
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
     * <p>The three rows the assignment points at have to exist: the restaurant and the
     * collaborator cannot be soft deleted, and the job position cannot be missing. The start
     * date is required, and it cannot precede the day the collaborator was hired.
     *
     * <p>A collaborator cannot be in two places at the same time in the same restaurant: the
     * assignment is refused when he already holds one there on the period it covers. Two
     * assignments whose periods do not overlap are a rotation: the collaborator leaves the
     * restaurant and comes back, and his history stays valid.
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
     * <p>Only the assignments that are not over are editable: an assignment that ended is the
     * history of the collaborator, and the history is read-only.
     *
     * <p>The end date closes the assignment: it is the last day the collaborator works, and it
     * cannot precede the start date. It may be in the future — that is how a rotation is
     * prepared: the collaborator leaves on the 28th of February, and the administrator posts him
     * again on the 1st of March. The period the assignment holds after the edition cannot
     * overlap another assignment of the same collaborator in the same restaurant.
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
     * <p>Only the assignments that are not over are editable: an assignment that ended is the
     * history of the collaborator, and the history is read-only.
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

    /**
     * The assignment of a collaborator, when it can still be edited.
     *
     * @param employeeId   identifier of the collaborator the assignment belongs to
     * @param assignmentId identifier of the assignment
     * @return the assignment to edit
     * @throws AssignmentNotFoundException when no assignment of that collaborator carries that
     *                                     identifier
     * @throws ClosedAssignmentException   when the assignment is over
     */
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

    /**
     * Checks that the collaborator does not already hold an assignment in the restaurant on the
     * period the new one covers.
     *
     * <p>Two assignments overlap when they share at least one day: a collaborator cannot be twice
     * in the same team on the same day. The assignment being edited is left out of the
     * comparison, and the ones whose period is over do not count.
     *
     * @param restaurantId identifier of the restaurant the collaborator joins
     * @param employeeId   identifier of the collaborator being assigned
     * @param employee     the collaborator being assigned
     * @param restaurant   the restaurant the collaborator joins
     * @param startDate    the day the new assignment starts on
     * @param endDate      the day the new assignment ends on, {@code null} when it goes on
     * @param excludedId   identifier of the assignment to leave out, {@code null} when a new one is
     *                     being created
     * @throws DuplicateAssignmentException when the collaborator already holds an assignment there
     *                                      on that period
     */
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

    /**
     * Checks that the assignment does not end before it starts.
     *
     * <p>An assignment is a period: it ends on the last day the collaborator works, and that day
     * cannot be before the day he joined the restaurant.
     *
     * @param startDate the day the collaborator joined the restaurant
     * @param endDate   the day the collaborator left it, {@code null} when the assignment goes on
     * @throws EndDateBeforeStartDateException when the assignment ends before it starts
     */
    private void checkEndDate(LocalDate startDate, LocalDate endDate) {
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new EndDateBeforeStartDateException(startDate, endDate);
        }
    }

    /**
     * The name of a collaborator, as the logs and the exceptions show it: the last name and the
     * first name.
     *
     * @param employee the collaborator
     * @return the name of the collaborator
     */
    private String fullName(Employee employee) {
        return employee.getLastName() + " " + employee.getFirstName();
    }

    /**
     * The current day, read from the clock of the application.
     *
     * @return the current day
     */
    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
