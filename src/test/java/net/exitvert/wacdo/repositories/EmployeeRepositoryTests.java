package net.exitvert.wacdo.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.Employee;

@SpringBootTest
class EmployeeRepositoryTests {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private JobPositionRepository jobPositionRepository;

    @Test
    void demoDataIsSeededInDevelopment() {
        assertThat(employeeRepository.count()).isEqualTo(15);
    }

    @Test
    void filtersOnLastNameAreCaseInsensitive() {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.lastNameContains("mCroY"));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void filtersOnFirstName() {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.firstNameContains("alice"));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void filtersOnEmail() {
        Specification<Employee> byDomain = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.emailContains("@wacdo.fr"));
        Specification<Employee> byName = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.emailContains("mcroy"));

        assertThat(employeeRepository.findAll(byDomain, PageRequest.of(0, 10)).getTotalElements())
                .isEqualTo(15);
        assertThat(employeeRepository.findAll(byName, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void filtersCombine() {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.lastNameContains("frite"))
                .and(EmployeeSpecifications.firstNameContains("julie"))
                .and(EmployeeSpecifications.emailContains("julie"));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    /** A blank criterion is ignored instead of filtering everything out. */
    @Test
    void blankCriteriaAreIgnored() {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.lastNameContains("   "));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10)).getTotalElements())
                .isEqualTo(15);
    }

    /**
     * A searched value is data, not a pattern: the wildcards it may contain have to be escaped,
     * otherwise a "%" would match every collaborator.
     */
    @Test
    void treatsTheWildcardsOfASearchedValueAsLiteralCharacters() {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.emailContains("%"));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10))).isEmpty();
    }

    /**
     * A French user types "chloe" without the accent and still expects to find Chloé GIRARD.
     */
    @Test
    void filtersOnFirstNameIgnoringTheAccents() {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.firstNameContains("chloe"));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    /**
     * The sort ignores the accents: "Émile Testa" comes before "Zola Testa", although the
     * accented character is compared after the others in the raw comparison.
     */
    @Test
    @Transactional
    void sortsByLastNameIgnoringTheAccents() {
        employeeRepository.saveAndFlush(employee("Émile", "emile.testa@wacdo.fr"));
        employeeRepository.saveAndFlush(employee("Zola", "zola.testa@wacdo.fr"));

        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.sortByLastName())
                .and(EmployeeSpecifications.firstNameContains("Testa"));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10)))
                .extracting(Employee::getLastName)
                .containsExactly("Émile", "Zola");
    }

    private static Employee employee(String lastName, String email) {
        Employee employee = new Employee();
        employee.setLastName(lastName);
        employee.setFirstName("Testa");
        employee.setEmail(email);
        employee.setHireDate(LocalDate.of(2026, 1, 1));
        return employee;
    }

    /** A soft deleted collaborator is excluded by the default filter. */
    @Test
    @Transactional
    void softDeletedCollaboratorsAreExcluded() {
        Employee deleted = new Employee();
        deleted.setLastName("Supprimé");
        deleted.setFirstName("Test");
        deleted.setEmail("supprime.test@wacdo.fr");
        deleted.setHireDate(LocalDate.of(2026, 1, 1));
        deleted.setDeletedAt(LocalDateTime.of(2026, 2, 1, 10, 0));
        employeeRepository.saveAndFlush(deleted);

        Specification<Employee> filters = EmployeeSpecifications.notDeleted();

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10)).getTotalElements())
                .isEqualTo(15);
        assertThat(employeeRepository.findAll(EmployeeSpecifications.notDeleted(), PageRequest.of(0, 10))
                .getContent()).extracting(Employee::getEmail)
                .doesNotContain("supprime.test@wacdo.fr");
    }

    /**
     * The email of a collaborator is unique, and the comparison ignores the case.
     */
    @Test
    void findsTheCollaboratorByFoldedEmail() {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.hasFoldedEmail("RONALD.MCROY@WACDO.FR"));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10)))
                .extracting(Employee::getEmail)
                .containsExactly("ronald.mcroy@wacdo.fr");
    }

    /**
     * A collaborator keeps its own email while it is edited.
     */
    @Test
    void leavesTheCollaboratorOutOfTheSearchWhenItIsExcluded() {
        Employee collaborator = employeeRepository.findAll().getFirst();
        Long id = collaborator.getId();

        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.hasFoldedEmail(collaborator.getEmail()))
                .and(EmployeeSpecifications.idNot(id));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10))).isEmpty();
    }

    /**
     * A collaborator is available when no assignment of his is running on that day: he has none
     * at all, or the one he has has not started yet.
     *
     * <p>The demo set holds the two cases: Pierre PATATE has no assignment at all, and Sylvie
     * VACQUIN has one that starts in three months.
     */
    @Test
    void returnsTheCollaboratorsWhoAreAvailable() {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.availableOn(LocalDate.now()))
                .and(EmployeeSpecifications.sortByLastName());

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10)))
                .extracting(Employee::getLastName)
                .containsExactly("PATATE", "VACQUIN");
    }

    /**
     * A collaborator whose assignments are all over is available: he is not in post any more, and
     * the administrator may post him again.
     */
    @Test
    @Transactional
    void keepsTheCollaboratorsWhoseAssignmentsAreOver() {
        Employee gone = employee("Parti", "parti.test@wacdo.fr");
        employeeRepository.saveAndFlush(gone);

        Assignment assignment = new Assignment();
        assignment.setEmployee(gone);
        assignment.setRestaurant(restaurantRepository.findAll().getFirst());
        assignment.setJobPosition(jobPositionRepository.findAll().getFirst());
        assignment.setStartDate(LocalDate.of(2024, 1, 1));
        assignment.setEndDate(LocalDate.of(2024, 12, 31));
        assignmentRepository.saveAndFlush(assignment);

        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.availableOn(LocalDate.now()));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10)))
                .extracting(Employee::getEmail)
                .contains("parti.test@wacdo.fr");
    }

    /**
     * A collaborator whose assignment is running is not available: he is in post.
     */
    @Test
    @Transactional
    void leavesTheCollaboratorsInPostOutOfTheAvailableOnes() {
        Employee inPost = employee("EnPoste", "enposte.test@wacdo.fr");
        employeeRepository.saveAndFlush(inPost);

        Assignment assignment = new Assignment();
        assignment.setEmployee(inPost);
        assignment.setRestaurant(restaurantRepository.findAll().getFirst());
        assignment.setJobPosition(jobPositionRepository.findAll().getFirst());
        assignment.setStartDate(LocalDate.of(2024, 1, 1));
        assignmentRepository.saveAndFlush(assignment);

        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.availableOn(LocalDate.now()));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 10)))
                .extracting(Employee::getEmail)
                .doesNotContain("enposte.test@wacdo.fr");
    }

    /**
     * Without a restaurant, the criterion that leaves aside the collaborators in post in that
     * restaurant leaves everybody in: it is the criterion of calling screens that do not choose
     * a restaurant.
     */
    @Test
    void leavesEveryCollaboratorWhenNoRestaurantIsGiven() {
        Specification<Employee> filters = EmployeeSpecifications.notDeleted()
                .and(EmployeeSpecifications.notAssignedTo(null, LocalDate.now()));

        assertThat(employeeRepository.findAll(filters, PageRequest.of(0, 20))).hasSize(15);
    }
}
