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

    /**
     * A collaborator is available when no assignment of his is running on the current day: he has
     * none at all, or the one he has has not started yet.
     */
    @Test
    void returnsTheCollaboratorsWhoAreAvailable() {
        Page<EmployeeSummary> results = employeeService.search(null, null, null, true, 0);

        assertThat(results.getTotalElements()).isEqualTo(2);
        assertThat(results.getContent()).extracting(EmployeeSummary::lastName)
                .containsExactly("PATATE", "VACQUIN");
    }

    /**
     * The availability is a criterion like the others: it combines with the text filters.
     */
    @Test
    void combinesTheAvailabilityWithTheOtherCriteria() {
        Page<EmployeeSummary> results = employeeService.search("vacquin", null, null, true, 0);

        assertThat(results.getContent()).extracting(EmployeeSummary::lastName).containsExactly("VACQUIN");

        Page<EmployeeSummary> none = employeeService.search("mcroy", null, null, true, 0);

        assertThat(none.getContent()).isEmpty();
    }

    /**
     * A French user types "chloe" without the accent and still expects to find Chloé GIRARD.
     */
    @Test
    void filtersOnFirstNameIgnoringTheAccents() {
        Page<EmployeeSummary> results = employeeService.search(null, "chloe", null, false, 0);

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

    /**
     * The list of choices of the assignment screen holds the collaborators who are not in post
     * in the restaurant, sorted by the name, and no collaborator who has left the company.
     */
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

    /**
     * A collaborator who is in post in another restaurant is still proposed: he is not in post
     * in this one.
     */
    @Test
    void keepsTheCollaboratorsWhoAreInPostInAnotherRestaurant() {
        List<EmployeeSummary> collaborators = employeeService.findAssignable(restaurantId("WacDO Bordeaux - Lac"));

        assertThat(collaborators).extracting(EmployeeSummary::lastName)
                .contains("FRITE", "MCROY", "PATATE");
    }

    /**
     * The identifier of the restaurant of the given name.
     *
     * @param name the name of the restaurant
     * @return the identifier of the restaurant
     */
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

    /**
     * The sheet of a collaborator carries his whole identity: his coordinates, his hire date, his
     * rights and his technical timestamps.
     */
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

    /**
     * A collaborator that does not exist has no sheet to display.
     */
    @Test
    void refusesToReadAnUnknownCollaborator() {
        assertThatThrownBy(() -> employeeService.findById(999L))
                .isInstanceOf(EmployeeNotFoundException.class)
                .hasMessageContaining("999");
    }

    /**
     * A collaborator who has left the company has no sheet either: he does not show up in the
     * listings any more, and his history stays in the assignments.
     */
    @Test
    void refusesToReadASoftDeletedCollaborator() {
        Employee deleted = employeeRepository.findAll().getFirst();
        deleted.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(deleted);

        assertThatThrownBy(() -> employeeService.findById(deleted.getId()))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    /**
     * The collaborator of the given name.
     *
     * @param lastName the last name of the collaborator
     * @return the collaborator
     */
    private Employee employeeOf(String lastName) {
        return employeeRepository.findAll().stream()
                .filter(employee -> lastName.equals(employee.getLastName())).findFirst().orElseThrow();
    }

    /**
     * The edition of a collaborator stores the last name in upper case, like the creation does.
     */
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

    /**
     * The collaborator keeps his own email: the comparison of the emails leaves him aside.
     */
    @Test
    void keepsTheEmailOfTheCollaborator() {
        Employee patate = employeeOf("PATATE");

        EmployeeSummary updated = employeeService.update(patate.getId(), "PATATE", "Pierre",
                "pierre.patate@wacdo.fr", LocalDate.of(2026, 1, 10), false, null);

        assertThat(updated.email()).isEqualTo("pierre.patate@wacdo.fr");
    }

    /**
     * The email of another collaborator is refused: it is unique among the active ones.
     */
    @Test
    void refusesToUpdateACollaboratorWhoseEmailIsAlreadyTaken() {
        Employee patate = employeeOf("PATATE");

        assertThatThrownBy(() -> employeeService.update(patate.getId(), "PATATE", "Pierre",
                "ronald.mcroy@wacdo.fr", LocalDate.of(2026, 1, 10), false, null))
                .isInstanceOf(DuplicateEmployeeEmailException.class)
                .hasMessageContaining("porte déjà l'email");
    }

    /**
     * A blank password keeps the current one: the administrator edits the profile of a
     * collaborator without touching his access.
     */
    @Test
    void keepsThePasswordWhenTheFieldIsEmpty() {
        Employee alice = employeeOf("LAITUE");
        String hash = alice.getPassword();

        employeeService.update(alice.getId(), "LAITUE", "Alice", "alice.laitue@wacdo.fr",
                LocalDate.of(2019, 5, 13), false, "");

        Employee saved = employeeRepository.findById(alice.getId()).orElseThrow();
        assertThat(saved.getPassword()).isEqualTo(hash);
    }

    /**
     * A password that is typed replaces the current one, and it is stored hashed.
     */
    @Test
    void changesThePasswordWhenItIsTyped() {
        Employee alice = employeeOf("LAITUE");

        employeeService.update(alice.getId(), "LAITUE", "Alice", "alice.laitue@wacdo.fr",
                LocalDate.of(2019, 5, 13), false, "nouveau-mot-de-passe");

        Employee saved = employeeRepository.findById(alice.getId()).orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo("nouveau-mot-de-passe");
        assertThat(new BCryptPasswordEncoder().matches("nouveau-mot-de-passe", saved.getPassword())).isTrue();
    }

    /**
     * An administrator needs a password: he reaches the administration screens, and only an
     * authenticated user reaches them.
     */
    @Test
    void refusesToGiveTheRightsToACollaboratorWithoutAPassword() {
        Employee patate = employeeOf("PATATE");

        assertThatThrownBy(() -> employeeService.update(patate.getId(), "PATATE", "Pierre",
                "pierre.patate@wacdo.fr", LocalDate.of(2026, 1, 10), true, ""))
                .isInstanceOf(MissingAdminPasswordException.class);
    }

    /**
     * An administrator who already has a password keeps it: he does not type it again to edit
     * his own profile.
     */
    @Test
    void acceptsAnAdministratorWithoutANewPassword() {
        Employee mcroy = employeeOf("MCROY");

        EmployeeSummary updated = employeeService.update(mcroy.getId(), "MCROY", "Ronald",
                "ronald.mcroy@wacdo.fr", LocalDate.of(2019, 3, 12), true, "");

        assertThat(updated.admin()).isTrue();
        assertThat(employeeRepository.findById(mcroy.getId()).orElseThrow().getPassword()).isNotNull();
    }

    /**
     * The hire date cannot be moved after the start of the first assignment: a collaborator
     * cannot be in post before the day he joined the company.
     */
    @Test
    void refusesAHireDateAfterTheFirstAssignment() {
        Employee alice = employeeOf("LAITUE");

        assertThatThrownBy(() -> employeeService.update(alice.getId(), "LAITUE", "Alice",
                "alice.laitue@wacdo.fr", LocalDate.of(2019, 5, 14), false, null))
                .isInstanceOf(HireDateAfterFirstAssignmentException.class)
                .hasMessageContaining("LAITUE Alice")
                .hasMessageContaining("13/05/2019");
    }

    /**
     * The hire date of the day his first assignment starts is a valid beginning.
     */
    @Test
    void acceptsAHireDateOnTheFirstAssignment() {
        Employee alice = employeeOf("LAITUE");

        EmployeeSummary updated = employeeService.update(alice.getId(), "LAITUE", "Alice",
                "alice.laitue@wacdo.fr", LocalDate.of(2019, 5, 13), false, null);

        assertThat(updated.hireDate()).isEqualTo(LocalDate.of(2019, 5, 13));
    }

    /**
     * A collaborator who does not exist has no sheet to edit.
     */
    @Test
    void refusesToUpdateAnUnknownCollaborator() {
        assertThatThrownBy(() -> employeeService.update(999L, "PATATE", "Pierre",
                "pierre.patate@wacdo.fr", LocalDate.of(2026, 1, 10), false, null))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    /**
     * A collaborator who has left the company has no sheet to edit either.
     */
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

    /**
     * The last name is stored in upper case, so that the last name of a collaborator is told
     * apart from the first name at a glance.
     */
    @Test
    void storesTheLastNameInUpperCase() {
        EmployeeSummary created = employeeService.create("dupont", "Marie", "marie.dupont@wacdo.fr",
                LocalDate.of(2026, 11, 23), false, null);

        assertThat(created.lastName()).isEqualTo("DUPONT");
    }

    /**
     * The upper case keeps the accents, and it is the French one: the dotless i of the Turkish
     * locale is not used here.
     */
    @Test
    void storesTheLastNameInUpperCaseKeepingTheAccents() {
        EmployeeSummary created = employeeService.create("Éloïse", "Zoé", "zoe.eloise@wacdo.fr",
                LocalDate.of(2026, 11, 23), false, null);

        assertThat(created.lastName()).isEqualTo("ÉLOÏSE");
    }

    /**
     * The password is stored hashed, and never in clear.
     */
    @Test
    void hashesThePasswordOfTheCollaborator() {
        employeeService.create("Martin", "Camille", "camille.martin@wacdo.fr", LocalDate.of(2026, 11, 23), false,
                "collaborateur");

        Employee saved = employeeRepository.findByEmailIgnoreCaseAndDeletedAtIsNull("camille.martin@wacdo.fr")
                .orElseThrow();

        assertThat(saved.getPassword()).isNotNull().isNotEqualTo("collaborateur");
        assertThat(new BCryptPasswordEncoder().matches("collaborateur", saved.getPassword())).isTrue();
    }

    /**
     * A collaborator without a password has no access to the application, which is the case of
     * the staff of the demo set.
     */
    @Test
    void leavesThePasswordEmptyWhenTheCollaboratorHasNoAccess() {
        employeeService.create("Martin", "Camille", "camille.martin@wacdo.fr", LocalDate.of(2026, 11, 23), false, "  ");

        Employee saved = employeeRepository.findByEmailIgnoreCaseAndDeletedAtIsNull("camille.martin@wacdo.fr")
                .orElseThrow();

        assertThat(saved.getPassword()).isNull();
    }

    /**
     * The email of a collaborator is unique, and the comparison ignores the case.
     */
    @Test
    void refusesToCreateACollaboratorWhoseEmailIsAlreadyTaken() {
        assertThatThrownBy(() -> employeeService.create("McRoy", "Ronald", "RONALD.MCROY@WACDO.FR",
                LocalDate.of(2026, 11, 23), false, null))
                .isInstanceOf(DuplicateEmployeeEmailException.class)
                .hasMessageContaining("porte déjà l'email");
    }

    /**
     * A collaborator that is soft deleted does not hold its email any more: the email of a
     * collaborator who left the company can be given to a new one.
     */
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

    /**
     * An administrator reaches the administration screens, and only an authenticated user
     * reaches them: an administrator without a password would have no account to connect with.
     */
    @Test
    void refusesToCreateAnAdministratorWithoutAPassword() {
        assertThatThrownBy(() -> employeeService.create("Martin", "Camille", "camille.martin@wacdo.fr",
                LocalDate.of(2026, 11, 23), true, "  "))
                .isInstanceOf(MissingAdminPasswordException.class)
                .hasMessageContaining("Un administrateur doit avoir un mot de passe");
    }

    /**
     * An administrator with a password is an ordinary collaborator, with the rights of the
     * administration.
     */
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
