package net.exitvert.wacdo.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Employee;
import net.exitvert.wacdo.repositories.EmployeeRepository;
import net.exitvert.wacdo.repositories.RestaurantRepository;

@SpringBootTest
@Transactional
class EmployeeServiceTests {

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Test
    void returnsTheActiveCollaborators() {
        Page<EmployeeSummary> results = employeeService.search(null, null, null, false, 0);

        assertThat(results.getTotalElements()).isEqualTo(15);
        assertThat(namesOf(results)).isSorted()
                .contains("FRITE Julie", "MCROY Ronald");
    }

    @Test
    void splitsTheCollaboratorsAcrossPages() {
        Page<EmployeeSummary> first = employeeService.search(null, null, null, false, 0);
        Page<EmployeeSummary> second = employeeService.search(null, null, null, false, 1);
        Page<EmployeeSummary> last = employeeService.search(null, null, null, false, 2);

        assertThat(first.getTotalPages()).isEqualTo(2);
        assertThat(first.getContent()).hasSize(10);
        assertThat(second.getContent()).hasSize(5);
        assertThat(last.getContent()).isEmpty();
    }

    @Test
    void neverRepeatsACollaboratorAcrossPages() {
        List<String> names = new ArrayList<>();
        for (int page = 0; page < 2; page++) {
            names.addAll(namesOf(employeeService.search(null, null, null, false, page)));
        }

        assertThat(names).hasSize(15).doesNotHaveDuplicates()
                .contains("MCROY Ronald");
    }

    @Test
    void ignoresBlankFilterCriteria() {
        Page<EmployeeSummary> results = employeeService.search("", "  ", null, false, 0);

        assertThat(results.getTotalElements()).isEqualTo(15);
    }

    @Test
    void combinesTheFilterCriteria() {
        Page<EmployeeSummary> results = employeeService.search("mcroy", "ronald", "wacdo.fr", false, 0);

        assertThat(results.getContent()).extracting(EmployeeSummary::lastName).containsExactly("MCROY");
    }

    @Test
    void returnsTheCollaboratorsWhoAreAvailable() {
        Page<EmployeeSummary> results = employeeService.search(null, null, null, true, 0);

        assertThat(results.getTotalElements()).isEqualTo(2);
        assertThat(results.getContent()).extracting(EmployeeSummary::lastName)
                .containsExactly("PATATE", "VACQUIN");
    }

    @Test
    void combinesTheAvailabilityWithTheOtherCriteria() {
        Page<EmployeeSummary> results = employeeService.search("vacquin", null, null, true, 0);

        assertThat(results.getContent()).extracting(EmployeeSummary::lastName).containsExactly("VACQUIN");

        Page<EmployeeSummary> none = employeeService.search("mcroy", null, null, true, 0);

        assertThat(none.getContent()).isEmpty();
    }

    @Test
    void filtersOnFirstNameIgnoringTheAccents() {
        Page<EmployeeSummary> results = employeeService.search(null, "chloe", null, false, 0);

        assertThat(results.getContent()).extracting(EmployeeSummary::firstName).containsExactly("Chloé");
    }

    @Test
    void sortsTheCollaboratorsByLastNameIgnoringTheAccents() {
        employeeRepository.saveAndFlush(employee("Émile", "emile.testa@wacdo.fr"));
        employeeRepository.saveAndFlush(employee("Zola", "zola.testa@wacdo.fr"));

        Page<EmployeeSummary> results = employeeService.search(null, "Testa", null, false, 0);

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

        Page<EmployeeSummary> results = employeeService.search(null, null, null, false, 0);

        assertThat(results.getTotalElements()).isEqualTo(14);
        assertThat(results.getContent()).extracting(EmployeeSummary::lastName)
                .doesNotContain(deleted.getLastName());
    }

    @Test
    void returnsTheCollaboratorsWhoAreNotInPostInTheRestaurant() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");
        Employee deleted = employeeRepository.findAll().getFirst();
        deleted.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(deleted);

        List<EmployeeSummary> collaborators = employeeService.findAssignable(restaurant);

        // Alice LAITUE is in post in that restaurant: she is not proposed.
        assertThat(collaborators).hasSize(13);
        assertThat(collaborators).extracting(EmployeeSummary::lastName).doesNotContain("LAITUE");
        assertThat(collaborators).extracting(EmployeeSummary::lastName).doesNotContain(deleted.getLastName());
        assertThat(collaborators).extracting(EmployeeSummary::lastName).isSorted();
    }

    @Test
    void keepsTheCollaboratorsWhoAreInPostInAnotherRestaurant() {
        List<EmployeeSummary> collaborators = employeeService.findAssignable(restaurantId("WacDO Bordeaux - Lac"));

        assertThat(collaborators).extracting(EmployeeSummary::lastName)
                .contains("FRITE", "MCROY", "PATATE");
    }

    private Long restaurantId(String name) {
        return restaurantRepository.findAll().stream()
                .filter(restaurant -> name.equals(restaurant.getName())).findFirst().orElseThrow().getId();
    }

    @Test
    void readsANegativePageNumberAsTheFirstPage() {
        Page<EmployeeSummary> results = employeeService.search(null, null, null, false, -1);

        assertThat(results.getNumber()).isZero();
        assertThat(results.getContent()).hasSize(10);
    }

    @Test
    void exposesTheAdminFlagWithoutThePassword() {
        EmployeeSummary summary = employeeService.search("mcroy", null, null, false, 0).getContent().getFirst();

        assertThat(summary.email()).isEqualTo("ronald.mcroy@wacdo.fr");
        assertThat(summary.admin()).isTrue();
    }

    @Test
    void readsTheSheetOfACollaborator() {
        EmployeeDetail detail = employeeService.findById(employeeOf("MCROY").getId());

        assertThat(detail.lastName()).isEqualTo("MCROY");
        assertThat(detail.firstName()).isEqualTo("Ronald");
        assertThat(detail.email()).isEqualTo("ronald.mcroy@wacdo.fr");
        assertThat(detail.hireDate()).isNotNull();
        assertThat(detail.admin()).isTrue();
        assertThat(detail.createdAt()).isNotNull();
        assertThat(detail.updatedAt()).isNotNull();
    }

    @Test
    void refusesToReadAnUnknownCollaborator() {
        assertThatThrownBy(() -> employeeService.findById(999L))
                .isInstanceOf(EmployeeNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void refusesToReadASoftDeletedCollaborator() {
        Employee deleted = employeeRepository.findAll().getFirst();
        deleted.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(deleted);

        assertThatThrownBy(() -> employeeService.findById(deleted.getId()))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    private Employee employeeOf(String lastName) {
        return employeeRepository.findAll().stream()
                .filter(employee -> lastName.equals(employee.getLastName())).findFirst().orElseThrow();
    }

    @Test
    void updatesACollaborator() {
        Employee patate = employeeOf("PATATE");

        EmployeeSummary updated = employeeService.update(patate.getId(), "Patate", "Pierre",
                "pierre.patate@wacdo.fr", LocalDate.of(2026, 1, 10), false, null);

        assertThat(updated.lastName()).isEqualTo("PATATE");
        assertThat(updated.firstName()).isEqualTo("Pierre");
        assertThat(updated.email()).isEqualTo("pierre.patate@wacdo.fr");
        assertThat(updated.hireDate()).isEqualTo(LocalDate.of(2026, 1, 10));

        Employee saved = employeeRepository.findById(patate.getId()).orElseThrow();
        assertThat(saved.getLastName()).isEqualTo("PATATE");
    }

    @Test
    void keepsTheEmailOfTheCollaborator() {
        Employee patate = employeeOf("PATATE");

        EmployeeSummary updated = employeeService.update(patate.getId(), "PATATE", "Pierre",
                "pierre.patate@wacdo.fr", LocalDate.of(2026, 1, 10), false, null);

        assertThat(updated.email()).isEqualTo("pierre.patate@wacdo.fr");
    }

    @Test
    void refusesToUpdateACollaboratorWhoseEmailIsAlreadyTaken() {
        Employee patate = employeeOf("PATATE");

        assertThatThrownBy(() -> employeeService.update(patate.getId(), "PATATE", "Pierre",
                "ronald.mcroy@wacdo.fr", LocalDate.of(2026, 1, 10), false, null))
                .isInstanceOf(DuplicateEmployeeEmailException.class)
                .hasMessageContaining("porte déjà l’email");
    }

    @Test
    void keepsThePasswordWhenTheFieldIsEmpty() {
        Employee alice = employeeOf("LAITUE");
        String hash = alice.getPassword();

        employeeService.update(alice.getId(), "LAITUE", "Alice", "alice.laitue@wacdo.fr",
                LocalDate.of(2019, 5, 13), false, "");

        Employee saved = employeeRepository.findById(alice.getId()).orElseThrow();
        assertThat(saved.getPassword()).isEqualTo(hash);
    }

    @Test
    void changesThePasswordWhenItIsTyped() {
        Employee alice = employeeOf("LAITUE");

        employeeService.update(alice.getId(), "LAITUE", "Alice", "alice.laitue@wacdo.fr",
                LocalDate.of(2019, 5, 13), false, "nouveau-mot-de-passe");

        Employee saved = employeeRepository.findById(alice.getId()).orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo("nouveau-mot-de-passe");
        assertThat(new BCryptPasswordEncoder().matches("nouveau-mot-de-passe", saved.getPassword())).isTrue();
    }

    @Test
    void refusesToGiveTheRightsToACollaboratorWithoutAPassword() {
        Employee patate = employeeOf("PATATE");

        assertThatThrownBy(() -> employeeService.update(patate.getId(), "PATATE", "Pierre",
                "pierre.patate@wacdo.fr", LocalDate.of(2026, 1, 10), true, ""))
                .isInstanceOf(MissingAdminPasswordException.class);
    }

    @Test
    void acceptsAnAdministratorWithoutANewPassword() {
        Employee mcroy = employeeOf("MCROY");

        EmployeeSummary updated = employeeService.update(mcroy.getId(), "MCROY", "Ronald",
                "ronald.mcroy@wacdo.fr", LocalDate.of(2019, 3, 12), true, "");

        assertThat(updated.admin()).isTrue();
        assertThat(employeeRepository.findById(mcroy.getId()).orElseThrow().getPassword()).isNotNull();
    }

    @Test
    void refusesAHireDateAfterTheFirstAssignment() {
        Employee alice = employeeOf("LAITUE");

        assertThatThrownBy(() -> employeeService.update(alice.getId(), "LAITUE", "Alice",
                "alice.laitue@wacdo.fr", LocalDate.of(2019, 5, 14), false, null))
                .isInstanceOf(HireDateAfterFirstAssignmentException.class)
                .hasMessageContaining("LAITUE Alice")
                .hasMessageContaining("13/05/2019");
    }

    @Test
    void acceptsAHireDateOnTheFirstAssignment() {
        Employee alice = employeeOf("LAITUE");

        EmployeeSummary updated = employeeService.update(alice.getId(), "LAITUE", "Alice",
                "alice.laitue@wacdo.fr", LocalDate.of(2019, 5, 13), false, null);

        assertThat(updated.hireDate()).isEqualTo(LocalDate.of(2019, 5, 13));
    }

    @Test
    void refusesToUpdateAnUnknownCollaborator() {
        assertThatThrownBy(() -> employeeService.update(999L, "PATATE", "Pierre",
                "pierre.patate@wacdo.fr", LocalDate.of(2026, 1, 10), false, null))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void refusesToUpdateASoftDeletedCollaborator() {
        Employee deleted = employeeRepository.findAll().getFirst();
        deleted.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(deleted);

        assertThatThrownBy(() -> employeeService.update(deleted.getId(), "TESTA", "Zola",
                deleted.getEmail(), LocalDate.of(2026, 1, 10), false, null))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    private static List<String> namesOf(Page<EmployeeSummary> page) {
        return page.getContent().stream()
                .map(summary -> summary.lastName() + " " + summary.firstName())
                .toList();
    }

    @Test
    void createsACollaborator() {
        EmployeeSummary created = employeeService.create("Martin", "Camille", "camille.martin@wacdo.fr",
                LocalDate.of(2026, 11, 23), false, null);

        assertThat(created.id()).isNotNull();
        assertThat(created.lastName()).isEqualTo("MARTIN");
        assertThat(created.firstName()).isEqualTo("Camille");
        assertThat(created.email()).isEqualTo("camille.martin@wacdo.fr");
        assertThat(created.hireDate()).isEqualTo(LocalDate.of(2026, 11, 23));
        assertThat(created.admin()).isFalse();
    }

    @Test
    void storesTheLastNameInUpperCase() {
        EmployeeSummary created = employeeService.create("dupont", "Marie", "marie.dupont@wacdo.fr",
                LocalDate.of(2026, 11, 23), false, null);

        assertThat(created.lastName()).isEqualTo("DUPONT");
    }

    @Test
    void storesTheLastNameInUpperCaseKeepingTheAccents() {
        EmployeeSummary created = employeeService.create("Éloïse", "Zoé", "zoe.eloise@wacdo.fr",
                LocalDate.of(2026, 11, 23), false, null);

        assertThat(created.lastName()).isEqualTo("ÉLOÏSE");
    }

    @Test
    void hashesThePasswordOfTheCollaborator() {
        employeeService.create("Martin", "Camille", "camille.martin@wacdo.fr", LocalDate.of(2026, 11, 23), false,
                "collaborateur");

        Employee saved = employeeRepository.findByEmailIgnoreCaseAndDeletedAtIsNull("camille.martin@wacdo.fr")
                .orElseThrow();

        assertThat(saved.getPassword()).isNotNull().isNotEqualTo("collaborateur");
        assertThat(new BCryptPasswordEncoder().matches("collaborateur", saved.getPassword())).isTrue();
    }

    @Test
    void leavesThePasswordEmptyWhenTheCollaboratorHasNoAccess() {
        employeeService.create("Martin", "Camille", "camille.martin@wacdo.fr", LocalDate.of(2026, 11, 23), false, "  ");

        Employee saved = employeeRepository.findByEmailIgnoreCaseAndDeletedAtIsNull("camille.martin@wacdo.fr")
                .orElseThrow();

        assertThat(saved.getPassword()).isNull();
    }

    @Test
    void refusesToCreateACollaboratorWhoseEmailIsAlreadyTaken() {
        assertThatThrownBy(() -> employeeService.create("McRoy", "Ronald", "RONALD.MCROY@WACDO.FR",
                LocalDate.of(2026, 11, 23), false, null))
                .isInstanceOf(DuplicateEmployeeEmailException.class)
                .hasMessageContaining("porte déjà l’email");
    }

    @Test
    void allowsTheEmailOfASoftDeletedCollaborator() {
        Employee deleted = employeeRepository.findAll().getFirst();
        String email = deleted.getEmail();
        deleted.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(deleted);

        EmployeeSummary created = employeeService.create("Testa", "Zola", email, LocalDate.of(2026, 11, 23), false,
                null);

        assertThat(created.email()).isEqualTo(email);
    }

    @Test
    void refusesToCreateAnAdministratorWithoutAPassword() {
        assertThatThrownBy(() -> employeeService.create("Martin", "Camille", "camille.martin@wacdo.fr",
                LocalDate.of(2026, 11, 23), true, "  "))
                .isInstanceOf(MissingAdminPasswordException.class)
                .hasMessageContaining("Un administrateur doit avoir un mot de passe");
    }

    @Test
    void createsAnAdministratorWithAPassword() {
        EmployeeSummary created = employeeService.create("Martin", "Camille", "camille.martin@wacdo.fr",
                LocalDate.of(2026, 11, 23), true, "collaborateur");

        assertThat(created.admin()).isTrue();

        Employee saved = employeeRepository.findByEmailIgnoreCaseAndDeletedAtIsNull("camille.martin@wacdo.fr")
                .orElseThrow();

        assertThat(new BCryptPasswordEncoder().matches("collaborateur", saved.getPassword())).isTrue();
    }
}
