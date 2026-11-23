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

import net.exitvert.wacdo.models.Employee;

@SpringBootTest
class EmployeeRepositoryTests {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void demoDataIsSeededInDevelopment() {
        assertThat(employeeRepository.count()).isEqualTo(14);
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
                .isEqualTo(14);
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
                .isEqualTo(14);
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
                .isEqualTo(14);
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
}
