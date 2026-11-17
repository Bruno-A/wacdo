package net.exitvert.wacdo.services;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Employee;
import net.exitvert.wacdo.repositories.EmployeeRepository;

@SpringBootTest
@Transactional
class EmployeeServiceTests {

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void returnsTheActiveCollaborators() {
        Page<EmployeeSummary> results = employeeService.search(null, null, null, 0);

        assertThat(results.getTotalElements()).isEqualTo(14);
        assertThat(namesOf(results)).isSorted()
                .contains("Frite Julie", "McRoy Ronald");
    }

    @Test
    void splitsTheCollaboratorsAcrossPages() {
        Page<EmployeeSummary> first = employeeService.search(null, null, null, 0);
        Page<EmployeeSummary> second = employeeService.search(null, null, null, 1);
        Page<EmployeeSummary> last = employeeService.search(null, null, null, 2);

        assertThat(first.getTotalPages()).isEqualTo(2);
        assertThat(first.getContent()).hasSize(10);
        assertThat(second.getContent()).hasSize(4);
        assertThat(last.getContent()).isEmpty();
    }

    @Test
    void neverRepeatsACollaboratorAcrossPages() {
        List<String> names = new ArrayList<>();
        for (int page = 0; page < 2; page++) {
            names.addAll(namesOf(employeeService.search(null, null, null, page)));
        }

        assertThat(names).hasSize(14).doesNotHaveDuplicates()
                .contains("McRoy Ronald");
    }

    @Test
    void ignoresBlankFilterCriteria() {
        Page<EmployeeSummary> results = employeeService.search("", "  ", null, 0);

        assertThat(results.getTotalElements()).isEqualTo(14);
    }

    @Test
    void combinesTheFilterCriteria() {
        Page<EmployeeSummary> results = employeeService.search("mcroy", "ronald", "wacdo.fr", 0);

        assertThat(results.getContent()).extracting(EmployeeSummary::lastName).containsExactly("McRoy");
    }

    /**
     * A French user types "chloe" without the accent and still expects to find Chloé Girard.
     */
    @Test
    void filtersOnFirstNameIgnoringTheAccents() {
        Page<EmployeeSummary> results = employeeService.search(null, "chloe", null, 0);

        assertThat(results.getContent()).extracting(EmployeeSummary::firstName).containsExactly("Chloé");
    }

    /**
     * The listing is sorted the French way: "Émile Testa" comes before "Zola Testa", although
     * the accented character sorts after the others in the raw comparison.
     */
    @Test
    void sortsTheCollaboratorsByLastNameIgnoringTheAccents() {
        employeeRepository.saveAndFlush(employee("Émile", "emile.testa@wacdo.fr"));
        employeeRepository.saveAndFlush(employee("Zola", "zola.testa@wacdo.fr"));

        Page<EmployeeSummary> results = employeeService.search(null, "Testa", null, 0);

        assertThat(results.getContent()).extracting(EmployeeSummary::lastName)
                .containsExactly("Émile", "Zola");
    }

    private static Employee employee(String lastName, String email) {
        Employee employee = new Employee();
        employee.setLastName(lastName);
        employee.setFirstName("Testa");
        employee.setEmail(email);
        employee.setHireDate(java.time.LocalDate.of(2026, 1, 1));
        return employee;
    }

    @Test
    void excludesTheSoftDeletedCollaborators() {
        Employee deleted = employeeRepository.findAll().getFirst();
        deleted.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(deleted);

        Page<EmployeeSummary> results = employeeService.search(null, null, null, 0);

        assertThat(results.getTotalElements()).isEqualTo(13);
        assertThat(results.getContent()).extracting(EmployeeSummary::lastName)
                .doesNotContain(deleted.getLastName());
    }

    @Test
    void readsANegativePageNumberAsTheFirstPage() {
        Page<EmployeeSummary> results = employeeService.search(null, null, null, -1);

        assertThat(results.getNumber()).isZero();
        assertThat(results.getContent()).hasSize(10);
    }

    @Test
    void exposesTheAdminFlagWithoutThePassword() {
        EmployeeSummary summary = employeeService.search("mcroy", null, null, 0).getContent().getFirst();

        assertThat(summary.email()).isEqualTo("ronald.mcroy@wacdo.fr");
        assertThat(summary.admin()).isTrue();
    }

    private static List<String> namesOf(Page<EmployeeSummary> page) {
        return page.getContent().stream()
                .map(summary -> summary.lastName() + " " + summary.firstName())
                .toList();
    }
}
