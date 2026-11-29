package net.exitvert.wacdo.services;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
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

    private final PasswordEncoder passwordEncoder;

    private final Clock clock;

    /**
     * Builds the service holding the rules of the collaborators.
     *
     * @param employeeRepository the repository of the collaborators
     * @param passwordEncoder    the encoder hashing the passwords
     * @param clock              the clock the current day is read from
     */
    public EmployeeService(EmployeeRepository employeeRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /**
     * Returns the active collaborators matching the given criteria.
     *
     * <p>Only the collaborators that are not soft deleted are returned, and the criteria combine:
     * an empty criterion is ignored. The results are sorted by last name — the French way, the
     * case and the accents ignored — and paginated.
     *
     * <p>When the availability is asked for, the collaborators who are available are returned
     * instead of all of them: a collaborator is available when no assignment of his is running on
     * the current day.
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
     * <p>A collaborator that is soft deleted has no screen: he has left the company, and he does
     * not show up in the listings any more. His history stays in the assignments, which the
     * administrator reads from the restaurant.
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
     * <p>They are the collaborators who have not left the company and who hold no assignment in
     * that restaurant on the current day: the administrator cannot assign somebody twice to the
     * same restaurant on the same period. They are sorted by last name — the French way, the case
     * and the accents ignored — and they are not paginated: the screen that needs them fills a
     * list of choices, and it needs them all.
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
     * <p>The fields are trimmed, the last name is stored in upper case, and the email has to be
     * free: no other active collaborator may carry the same email, neither with another case nor
     * with another accent. A collaborator that is soft deleted does not hold its email any more.
     *
     * <p>The password is optional: a collaborator without a password has no access to the
     * application, which is the case of the staff of the demo set. When there is a password, it
     * is hashed before being stored, and never kept in clear.
     *
     * <p>An administrator is an exception: he reaches the administration screens, and only an
     * authenticated user reaches them, so an administrator has to have a password.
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
        checkAdminHasAPassword(admin, trimmedPassword);

        String trimmedEmail = trim(email);
        checkEmailIsFree(trimmedEmail, null);

        Employee employee = new Employee();
        employee.setLastName(upperCase(trim(lastName)));
        employee.setFirstName(trim(firstName));
        employee.setEmail(trimmedEmail);
        employee.setHireDate(hireDate);
        employee.setAdmin(admin);
        employee.setPassword(hash(trimmedPassword));

        return EmployeeSummary.from(employeeRepository.save(employee));
    }

    /**
     * Checks that an administrator has a password.
     *
     * <p>The administrator reaches the administration screens, and only an authenticated user
     * reaches them: an administrator without a password would have no account to connect with,
     * and the rights could never be used.
     *
     * @param admin    whether the collaborator reaches the administration screens
     * @param password the password of the collaborator, already trimmed
     */
    private void checkAdminHasAPassword(boolean admin, String password) {
        if (admin && password.isEmpty()) {
            throw new MissingAdminPasswordException();
        }
    }

    /**
     * Checks that no other active collaborator carries the given email.
     *
     * @param email      the email to check, already trimmed
     * @param excludedId the identifier of the collaborator allowed to carry that email, or
     *                   {@code null} when a new collaborator is being created
     */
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

    /**
     * The hash of the password, or {@code null} when the collaborator has no access to the
     * application.
     *
     * @param password the password to hash, already trimmed
     * @return the hash of the password, {@code null} when the password is blank
     */
    private String hash(String password) {
        return password.isEmpty() ? null : passwordEncoder.encode(password);
    }

    /**
     * The text without its surrounding blanks, since a field is never padded.
     *
     * @param text the text to trim
     * @return the trimmed text, empty when the text is {@code null}
     */
    private static String trim(String text) {
        return text == null ? "" : text.trim();
    }

    /**
     * The text in upper case, which is how the last name of a collaborator is stored.
     *
     * <p>The upper case is the French one, and the accents are kept: "Éloïse" is stored as
     * "ÉLOÏSE". The {@link Locale#ROOT} locale is used on purpose: the Turkish one would turn
     * the dotless i into another letter.
     *
     * @param text the text to put in upper case
     * @return the text in upper case, empty when the text is {@code null}
     */
    private static String upperCase(String text) {
        return text == null ? "" : text.toUpperCase(Locale.ROOT);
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
