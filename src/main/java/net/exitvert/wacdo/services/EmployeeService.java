package net.exitvert.wacdo.services;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.Employee;
import net.exitvert.wacdo.repositories.AssignmentRepository;
import net.exitvert.wacdo.repositories.AssignmentSpecifications;
import net.exitvert.wacdo.repositories.EmployeeRepository;
import net.exitvert.wacdo.repositories.EmployeeSpecifications;

/**
 * Business logic of the collaborators.
 */
@Service
@Transactional(readOnly = true)
public class EmployeeService {

    private static final int PAGE_SIZE = 10;

    private static final Logger LOGGER = LoggerFactory.getLogger(EmployeeService.class);

    private final EmployeeRepository employeeRepository;

    private final AssignmentRepository assignmentRepository;

    private final PasswordEncoder passwordEncoder;

    private final Clock clock;

    /**
     * Builds the service holding the rules of the collaborators.
     *
     * @param employeeRepository   the repository of the collaborators
     * @param assignmentRepository the repository of the assignments, read to know the career of a
     *                             collaborator
     * @param passwordEncoder      the encoder hashing the passwords
     * @param clock                the clock the current day is read from
     */
    public EmployeeService(EmployeeRepository employeeRepository, AssignmentRepository assignmentRepository,
            PasswordEncoder passwordEncoder, Clock clock) {
        this.employeeRepository = employeeRepository;
        this.assignmentRepository = assignmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /**
     * Returns the active collaborators matching the given criteria.
     *
     * @param lastName   searched in the last name, ignored when blank
     * @param firstName  searched in the first name, ignored when blank
     * @param email      searched in the email, ignored when blank
     * @param available  whether the collaborators who are available are wanted
     * @param pageNumber zero-based index of the requested page, negative values are read as the
     *                   first page
     * @return the page of collaborators matching the criteria
     */
    public Page<EmployeeSummary> search(String lastName, String firstName, String email, boolean available,
            int pageNumber) {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.sortByLastName())
                .and(EmployeeSpecifications.lastNameContains(lastName))
                .and(EmployeeSpecifications.firstNameContains(firstName))
                .and(EmployeeSpecifications.emailContains(email));

        if (available) {
            filters = filters.and(EmployeeSpecifications.availableOn(today()));
        }

        PageRequest pageRequest = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE);

        return employeeRepository.findAll(filters, pageRequest).map(EmployeeSummary::from);
    }

    /**
     * Returns the active collaborator of the given identifier.
     *
     * @param id identifier of the collaborator
     * @return the collaborator of the given identifier
     * @throws EmployeeNotFoundException when no active collaborator carries that identifier
     */
    public EmployeeDetail findById(Long id) {
        return employeeRepository.findById(id)
                .filter(candidate -> !candidate.isDeleted())
                .map(EmployeeDetail::from)
                .orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    /**
     * Returns the collaborators who can be assigned to the given restaurant.
     *
     * @param restaurantId identifier of the restaurant the collaborators would join
     * @return the collaborators who can be assigned to the restaurant
     */
    public List<EmployeeSummary> findAssignable(Long restaurantId) {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.notAssignedTo(restaurantId, today()))
                .and(EmployeeSpecifications.sortByLastName());

        return employeeRepository.findAll(filters).stream()
                .map(EmployeeSummary::from)
                .toList();
    }

    /**
     * Creates a collaborator.
     *
     * @param lastName  the last name of the collaborator
     * @param firstName the first name of the collaborator
     * @param email     the email of the collaborator
     * @param hireDate  the date the collaborator was hired
     * @param admin     whether the collaborator reaches the administration screens
     * @param password  the password of the collaborator, empty when it has no access
     * @return the created collaborator
     * @throws DuplicateEmployeeEmailException when the email is already taken
     * @throws MissingAdminPasswordException    when an administrator has no password
     */
    @Transactional
    public EmployeeSummary create(String lastName, String firstName, String email, LocalDate hireDate,
            boolean admin, String password) {
        String trimmedPassword = trim(password);
        checkAdminHasAPassword(admin, trimmedPassword, null);

        String trimmedEmail = trim(email);
        checkEmailIsFree(trimmedEmail, null);

        Employee employee = new Employee();
        employee.setLastName(upperCase(trim(lastName)));
        employee.setFirstName(trim(firstName));
        employee.setEmail(trimmedEmail);
        employee.setHireDate(hireDate);
        employee.setAdmin(admin);
        employee.setPassword(hash(trimmedPassword));

        EmployeeSummary created = EmployeeSummary.from(employeeRepository.save(employee));

        LOGGER.info("Collaborator created: {} {} ({})", employee.getLastName(), employee.getFirstName(),
                employee.getEmail());

        return created;
    }

    /**
     * Updates a collaborator.
     *
     * @param id        identifier of the collaborator to update
     * @param lastName  the last name of the collaborator
     * @param firstName the first name of the collaborator
     * @param email     the email of the collaborator
     * @param hireDate  the date the collaborator was hired
     * @param admin     whether the collaborator reaches the administration screens
     * @param password  the new password of the collaborator, empty when it is not changed
     * @return the updated collaborator
     * @throws EmployeeNotFoundException            when no active collaborator carries that
     *                                             identifier
     * @throws DuplicateEmployeeEmailException      when the email is already taken
     * @throws MissingAdminPasswordException        when an administrator has no password at all
     * @throws HireDateAfterFirstAssignmentException when the hire date follows his first
     *                                                assignment
     */
    @Transactional
    public EmployeeSummary update(Long id, String lastName, String firstName, String email, LocalDate hireDate,
            boolean admin, String password) {

        Employee employee = employeeRepository.findById(id)
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(() -> new EmployeeNotFoundException(id));

        String trimmedPassword = trim(password);
        checkAdminHasAPassword(admin, trimmedPassword, employee.getPassword());

        String trimmedEmail = trim(email);
        checkEmailIsFree(trimmedEmail, id);

        checkHireDate(hireDate, employee);

        employee.setLastName(upperCase(trim(lastName)));
        employee.setFirstName(trim(firstName));
        employee.setEmail(trimmedEmail);
        employee.setHireDate(hireDate);
        employee.setAdmin(admin);

        if (!trimmedPassword.isEmpty()) {
            employee.setPassword(hash(trimmedPassword));
        }

        return EmployeeSummary.from(employeeRepository.save(employee));
    }

    private void checkAdminHasAPassword(boolean admin, String password, String currentPassword) {
        if (admin && password.isEmpty() && currentPassword == null) {
            throw new MissingAdminPasswordException();
        }
    }

    private void checkHireDate(LocalDate hireDate, Employee employee) {
        LocalDate firstAssignmentDate = firstAssignmentDate(employee.getId());

        if (firstAssignmentDate != null && hireDate.isAfter(firstAssignmentDate)) {
            throw new HireDateAfterFirstAssignmentException(hireDate,
                    employee.getLastName() + " " + employee.getFirstName(), firstAssignmentDate);
        }
    }

    private LocalDate firstAssignmentDate(Long employeeId) {
        Specification<Assignment> first = AssignmentSpecifications.forEmployee(employeeId)
                .and(AssignmentSpecifications.sortByStartDateAscending());

        return assignmentRepository.findAll(first, PageRequest.of(0, 1)).getContent().stream()
                .findFirst()
                .map(Assignment::getStartDate)
                .orElse(null);
    }

    private void checkEmailIsFree(String email, Long excludedId) {
        Specification<Employee> sameEmail = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.hasFoldedEmail(email));

        if (excludedId != null) {
            sameEmail = sameEmail.and(EmployeeSpecifications.idNot(excludedId));
        }

        if (employeeRepository.exists(sameEmail)) {
            throw new DuplicateEmployeeEmailException(email);
        }
    }

    private String hash(String password) {
        return password.isEmpty() ? null : passwordEncoder.encode(password);
    }

    private static String trim(String text) {
        return text == null ? "" : text.trim();
    }

    private static String upperCase(String text) {
        return text.toUpperCase(Locale.ROOT);
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
