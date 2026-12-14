package net.exitvert.wacdo.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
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

@SpringBootTest
@Transactional
class AssignmentServiceTests {

    @Autowired
    private AssignmentService assignmentService;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private JobPositionRepository jobPositionRepository;

    /**
     * The demo set gives the restaurant of Paris - Bastille a team of eleven collaborators, so
     * the listing of the team spans two pages.
     */
    @Test
    void returnsTheCollaboratorsInPostOfTheRestaurant() {
        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurantId("WacDO Paris - Bastille"), null,
                null, null, 0);

        assertThat(team.getTotalElements()).isEqualTo(11);
        assertThat(team.getTotalPages()).isEqualTo(2);
        assertThat(team.getContent()).extracting(AssignmentSummary::employeeLastName)
                .containsExactly("BLANC", "CHEVALIER", "DURAND", "FONTAINE", "GAUTHIER", "GIRARD", "LEFEBVRE",
                        "MCROY", "MERCIER", "MOREAU");
    }

    /**
     * The first page of the team holds ten collaborators, and the second one the last.
     */
    @Test
    void splitsTheTeamAcrossPages() {
        Long restaurant = restaurantId("WacDO Paris - Bastille");

        Page<AssignmentSummary> first = assignmentService.findActiveTeam(restaurant, null, null, null, 0);
        Page<AssignmentSummary> second = assignmentService.findActiveTeam(restaurant, null, null, null, 1);

        assertThat(first.getContent()).hasSize(10);
        assertThat(second.getContent()).hasSize(1);
        assertThat(second.getContent()).extracting(AssignmentSummary::employeeLastName).containsExactly("ROUSSEAU");
    }

    /**
     * An assignment that ended is a past one: it is not in post any more.
     */
    @Test
    void leavesTheEndedAssignmentsOutOfTheTeam() {
        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurantId("WacDO Paris - Bastille"), null,
                null, null, 0);

        assertThat(team.getContent()).extracting(AssignmentSummary::employeeLastName).doesNotContain("LAITUE");
    }

    /**
     * A collaborator who has left the company is not in post any more, whatever the assignment
     * says.
     */
    @Test
    void leavesTheSoftDeletedCollaboratorsOutOfTheTeam() {
        Employee mcroi = employeeRepository.findAll().stream()
                .filter(employee -> "MCROY".equals(employee.getLastName())).findFirst().orElseThrow();
        mcroi.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(mcroi);

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurantId("WacDO Paris - Bastille"), null,
                null, null, 0);

        assertThat(team.getTotalElements()).isEqualTo(10);
        assertThat(team.getContent()).extracting(AssignmentSummary::employeeLastName).doesNotContain("MCROY");
    }

    /**
     * The filter ignores the case: the last name is stored in upper case, and "Laitue" still
     * finds "LAITUE".
     */
    @Test
    void filtersOnTheNameOfTheCollaborator() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurant, "Laitue", null, null, 0);

        assertThat(team.getContent()).extracting(AssignmentSummary::employeeFirstName).containsExactly("Alice");
    }

    /**
     * The filter looks at the last name and at the first name.
     */
    @Test
    void filtersOnTheFirstNameOfTheCollaborator() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurant, "Alice", null, null, 0);

        assertThat(team.getContent()).hasSize(1);
    }

    /**
     * A French user types "Equipier polyvalent" without the accent and still expects to find the
     * "Équipier polyvalent" positions.
     */
    @Test
    void filtersOnTheJobPositionIgnoringTheAccents() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurant, null, "Equipier polyvalent",
                null, 0);

        assertThat(team.getContent()).extracting(AssignmentSummary::jobPositionTitle)
                .containsExactly("Équipier polyvalent");
    }

    /**
     * The criterion of the function is a choice among the functions, and not a search: a part of
     * a title matches nothing.
     */
    @Test
    void doesNotMatchAPartOfTheTitleOfAJobPosition() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        assertThat(assignmentService.findActiveTeam(restaurant, null, "equipier", null, 0).getContent())
                .isEmpty();
    }

    /**
     * The start date criterion keeps the assignments that started on that date or later.
     */
    @Test
    void filtersOnTheStartDate() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        assertThat(assignmentService.findActiveTeam(restaurant, null, null, LocalDate.of(2025, 1, 1), 0)
                .getContent()).hasSize(1);
        assertThat(assignmentService.findActiveTeam(restaurant, null, null, LocalDate.of(2025, 3, 1), 0)
                .getContent()).isEmpty();
    }

    @Test
    void ignoresBlankFilterCriteria() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurant, "", "  ", null, 0);

        assertThat(team.getTotalElements()).isEqualTo(1);
    }

    @Test
    void combinesTheFilterCriteria() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        assertThat(assignmentService.findActiveTeam(restaurant, "Laitue", "Manager de Restaurant", null, 0)
                .getContent()).isEmpty();
        assertThat(assignmentService.findActiveTeam(restaurant, "Laitue", "Équipier polyvalent", null, 0)
                .getContent()).hasSize(1);
    }

    /**
     * A team bigger than a page is paginated, like every other listing.
     */
    @Test
    void splitsALargeTeamAcrossPages() {
        Restaurant restaurant = restaurant("WacDO Test - Equipe");
        JobPosition jobPosition = jobPositionRepository.findAll().getFirst();
        List<Employee> collaborators = employeeRepository.findAll().stream().limit(12).toList();

        for (Employee collaborator : collaborators) {
            assignmentRepository.saveAndFlush(assignment(collaborator, restaurant, jobPosition, LocalDate.of(2024, 1, 1),
                    null));
        }

        Page<AssignmentSummary> first = assignmentService.findActiveTeam(restaurant.getId(), null, null, null, 0);
        Page<AssignmentSummary> second = assignmentService.findActiveTeam(restaurant.getId(), null, null, null, 1);

        assertThat(first.getContent()).hasSize(10);
        assertThat(second.getContent()).hasSize(2);
    }

    /**
     * The team is sorted by the name of the collaborator, the French way.
     */
    @Test
    void sortsTheTeamByTheNameOfTheCollaborator() {
        Restaurant restaurant = restaurant("WacDO Test - Equipe");
        JobPosition jobPosition = jobPositionRepository.findAll().getFirst();
        Employee accented = employee("Éclair", "Kevin");
        Employee plain = employee("Falaise", "Zoé");

        employeeRepository.saveAndFlush(accented);
        employeeRepository.saveAndFlush(plain);
        assignmentRepository.saveAndFlush(assignment(accented, restaurant, jobPosition, LocalDate.of(2024, 1, 1), null));
        assignmentRepository.saveAndFlush(assignment(plain, restaurant, jobPosition, LocalDate.of(2024, 1, 1), null));

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurant.getId(), null, null, null, 0);

        assertThat(team.getContent()).extracting(AssignmentSummary::employeeLastName)
                .containsExactly("Éclair", "Falaise");
    }

    /**
     * The view of the network holds every assignment of the chain, whatever its state, and it is
     * paginated like every other listing.
     */
    @Test
    void returnsEveryAssignmentOfTheNetwork() {
        Page<NetworkAssignmentSummary> assignments = assignmentService.findNetworkAssignments(null, null, null, null,
                null, null, 0);

        assertThat(assignments.getTotalElements()).isEqualTo(24);
        assertThat(assignments.getTotalPages()).isEqualTo(3);
        assertThat(assignments.getContent()).hasSize(10);
    }

    /**
     * The view of the network carries both sides of the assignment: the collaborator and the
     * restaurant he works in.
     */
    @Test
    void carriesTheCollaboratorAndTheRestaurantOfEveryAssignment() {
        NetworkAssignmentSummary assignment = assignmentService
                .findNetworkAssignments(null, null, null, null, "nantes", null, 0).getContent().getFirst();

        assertThat(assignment.employeeLastName()).isEqualTo("LAITUE");
        assertThat(assignment.employeeFirstName()).isEqualTo("Alice");
        assertThat(assignment.restaurantName()).isEqualTo("WacDO Nantes - Graslin");
        assertThat(assignment.restaurantCity()).isEqualTo("Nantes");
        assertThat(assignment.jobPositionTitle()).isEqualTo("Équipier polyvalent");
        assertThat(assignment.isPlanned()).isTrue();
    }

    /**
     * The criteria of the network combine: the city and the job position narrow the listing
     * down.
     */
    @Test
    void combinesTheCriteriaOfTheNetwork() {
        assertThat(assignmentService.findNetworkAssignments(null, null, null, null, "paris", null, 0)
                .getTotalElements()).isEqualTo(16);
        assertThat(assignmentService.findNetworkAssignments(null, "Responsable de Quart", null, null, "paris", null, 0)
                .getTotalElements()).isEqualTo(6);
        assertThat(assignmentService.findNetworkAssignments(null, "Responsable de Quart", null, null, "nantes", null, 0)
                .getContent()).isEmpty();
    }

    /**
     * The criteria of the network ignore the case and the accents, like every other text filter
     * of the application.
     */
    @Test
    void filtersTheNetworkIgnoringTheCaseAndTheAccents() {
        assertThat(assignmentService.findNetworkAssignments(null, "Equipier polyvalent", null, null, "BORDEAUX", "lac", 0)
                .getTotalElements()).isEqualTo(1);
    }

    /**
     * The criterion of the collaborator narrows the listing down to the assignments of one
     * person, across the whole chain.
     *
     * <p>Alice LAITUE holds six of them: two in Bordeaux - Lac, two in Lille - Vieux-Lille, one
     * in Paris - Bastille and the one she is about to start in Nantes - Graslin.
     */
    @Test
    void filtersTheNetworkOnTheCollaborator() {
        Page<NetworkAssignmentSummary> assignments = assignmentService.findNetworkAssignments("laitue", null,
                null, null, null, null, 0);

        assertThat(assignments.getTotalElements()).isEqualTo(6);
        assertThat(assignments.getContent()).extracting(NetworkAssignmentSummary::employeeLastName)
                .containsOnly("LAITUE");
    }

    /**
     * The criterion of the collaborator looks at the last name and at the first name.
     */
    @Test
    void filtersTheNetworkOnTheFirstNameOfTheCollaborator() {
        Page<NetworkAssignmentSummary> assignments = assignmentService.findNetworkAssignments("alice", null,
                null, null, null, null, 0);

        assertThat(assignments.getTotalElements()).isEqualTo(6);
    }

    /**
     * The criteria of the network combine: the collaborator and the city narrow the listing
     * down.
     */
    @Test
    void combinesTheCollaboratorWithTheOtherCriteria() {
        assertThat(assignmentService.findNetworkAssignments("laitue", null, null, null, "nantes", null, 0)
                .getTotalElements()).isEqualTo(1);
        assertThat(assignmentService.findNetworkAssignments("laitue", null, null, null, "paris", null, 0)
                .getTotalElements()).isEqualTo(1);
        assertThat(assignmentService.findNetworkAssignments("laitue", null, null, null, "tours", null, 0)
                .getContent()).isEmpty();
    }

    /**
     * The end date criterion leaves out the assignments that go on: they have not ended yet.
     */
    @Test
    void leavesTheRunningAssignmentsOutOfTheEndDateCriterion() {
        assertThat(assignmentService.findNetworkAssignments(null, null, null, LocalDate.of(2024, 12, 31), null, null, 0)
                .getTotalElements()).isEqualTo(7);
    }

    /**
     * The assignments of the network are sorted by their start date, the most recent one first.
     */
    @Test
    void sortsTheAssignmentsOfTheNetworkByTheStartDate() {
        List<NetworkAssignmentSummary> assignments = assignmentService
                .findNetworkAssignments(null, null, null, null, null, null, 0).getContent();

        assertThat(assignments).extracting(NetworkAssignmentSummary::startDate)
                .isSortedAccordingTo(Comparator.<LocalDate>reverseOrder());
    }

    /**
     * The listing is split across the pages, and no assignment changes from one page to the
     * next: the identifier breaks the ties of the start date.
     */
    @Test
    void splitsTheAssignmentsOfTheNetworkAcrossPages() {
        List<NetworkAssignmentSummary> assignments = Stream
                .of(0, 1, 2)
                .map(page -> assignmentService.findNetworkAssignments(null, null, null, null, null, null, page))
                .flatMap(page -> page.getContent().stream())
                .toList();

        assertThat(assignments).hasSize(24);
        assertThat(assignments).extracting(NetworkAssignmentSummary::id).doesNotHaveDuplicates();
    }

    /**
     * The assignments of a collaborator who has left the company stay visible: they are the
     * history of the network.
     */
    @Test
    void keepsTheAssignmentsOfTheSoftDeletedCollaborators() {
        Employee alice = employeeOf("LAITUE");
        alice.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(alice);

        Page<NetworkAssignmentSummary> assignments = assignmentService.findNetworkAssignments(null, null, null, null,
                null, null, 0);

        assertThat(assignments.getTotalElements()).isEqualTo(24);
        assertThat(assignments.getContent()).extracting(NetworkAssignmentSummary::employeeLastName).contains("LAITUE");
    }

    /**
     * The assignments of a restaurant that has left the network stay visible too.
     */
    @Test
    void keepsTheAssignmentsOfTheSoftDeletedRestaurants() {
        Restaurant restaurant = restaurantRepository.findAll().stream()
                .filter(candidate -> "WacDO Nantes - Graslin".equals(candidate.getName())).findFirst().orElseThrow();
        restaurant.setDeletedAt(LocalDateTime.now());
        restaurantRepository.saveAndFlush(restaurant);

        Page<NetworkAssignmentSummary> assignments = assignmentService.findNetworkAssignments(null, null, null, null,
                "nantes", null, 0);

        assertThat(assignments.getTotalElements()).isEqualTo(1);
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
     * The assignments of the collaborator are the ones that are still running and the ones that
     * ended.
     */
    @Test
    void returnsTheAssignmentsOfTheCollaborator() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findMyAssignments(alice.getId(), 0);

        assertThat(assignments.current()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Bordeaux - Lac");
        assertThat(assignments.history()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Paris - Bastille", "WacDO Lille - Vieux-Lille",
                        "WacDO Bordeaux - Lac", "WacDO Lille - Vieux-Lille");
    }

    /**
     * The assignments that have not started yet are the ones the administrator prepared in
     * advance: they are neither running, nor over.
     */
    @Test
    void returnsTheAssignmentsThatHaveNotStartedYet() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findMyAssignments(alice.getId(), 0);

        assertThat(assignments.planned()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Nantes - Graslin");
        assertThat(assignments.planned()).extracting(CollaboratorAssignmentSummary::state)
                .containsExactly(AssignmentState.PLANNED);
        assertThat(assignments.planned()).extracting(CollaboratorAssignmentSummary::startDate)
                .containsExactly(LocalDate.now().plusMonths(2));
    }

    /**
     * The demo set holds the two collaborators who have an account and an assignment that starts
     * in the future: they are the ones who show the "Affectations à venir" section of the screen
     * of the own assignments.
     */
    @Test
    void holdsTheAssignmentsThatHaveNotStartedYet() {
        CollaboratorAssignments assignments = assignmentService.findMyAssignments(employeeOf("FRITE").getId(), 0);

        assertThat(assignments.planned()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Tours - Plumereau");
        assertThat(assignments.current()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Lille - Vieux-Lille");
        assertThat(assignments.history()).isEmpty();
    }

    /**
     * The assignments of a collaborator are the ones of nobody else.
     */
    @Test
    void leavesTheAssignmentsOfTheOtherCollaboratorsOut() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findMyAssignments(alice.getId(), 0);

        assertThat(assignments.current()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .doesNotContain("WacDO Paris - Bastille");
    }

    /**
     * The history is sorted by the end date, the most recent one first.
     */
    @Test
    void sortsTheHistoryByTheEndDate() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findMyAssignments(alice.getId(), 0);

        assertThat(assignments.history()).extracting(CollaboratorAssignmentSummary::endDate)
                .containsExactly(LocalDate.of(2024, 12, 31), LocalDate.of(2022, 6, 19),
                        LocalDate.of(2021, 2, 26), LocalDate.of(2020, 1, 3));
    }

    /**
     * The current assignments carry the restaurant, the job position and the start date.
     */
    @Test
    void describesTheCurrentAssignment() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findMyAssignments(alice.getId(), 0);

        CollaboratorAssignmentSummary current = assignments.current().getFirst();
        assertThat(current.restaurantName()).isEqualTo("WacDO Bordeaux - Lac");
        assertThat(current.restaurantCity()).isEqualTo("Bordeaux");
        assertThat(current.jobPositionTitle()).isEqualTo("Équipier polyvalent");
        assertThat(current.startDate()).isEqualTo(LocalDate.of(2025, 2, 1));
        // The administrator prepared the rotation in advance: the assignment ends in the future,
        // and the collaborator is still in post until that day.
        assertThat(current.endDate()).isEqualTo(LocalDate.now().plusMonths(2).minusDays(1));
        assertThat(current.state()).isEqualTo(AssignmentState.ONGOING);
    }

    /**
     * A collaborator without any assignment has neither a current assignment nor a history:
     * this is the case of the staff member who is available.
     */
    @Test
    void returnsNothingForACollaboratorWithoutAssignment() {
        Employee patate = employeeOf("PATATE");

        CollaboratorAssignments assignments = assignmentService.findMyAssignments(patate.getId(), 0);

        assertThat(assignments.current()).isEmpty();
        assertThat(assignments.history()).isEmpty();
    }

    /**
     * The history is paginated, like every other listing.
     */
    @Test
    void paginatesTheHistory() {
        Restaurant restaurant = restaurant("WacDO Test - Parcours");
        JobPosition jobPosition = jobPositionRepository.findAll().getFirst();
        Employee employee = employee("Testa", "Kevin");
        employeeRepository.saveAndFlush(employee);

        for (int month = 1; month <= 12; month++) {
            assignmentRepository.saveAndFlush(assignment(employee, restaurant, jobPosition,
                    LocalDate.of(2024, month, 1), LocalDate.of(2024, month, 28)));
        }

        CollaboratorAssignments assignments = assignmentService.findMyAssignments(employee.getId(), 0);

        assertThat(assignments.history().getTotalElements()).isEqualTo(12);
        assertThat(assignments.history().getTotalPages()).isEqualTo(2);
        assertThat(assignments.history().getContent()).hasSize(10);
    }

    /**
     * The sheet of a collaborator holds the three series of assignments: the ones that are
     * coming, the ones that are running, and the ones that are over.
     */
    @Test
    void returnsTheAssignmentsOfTheSheetOfTheCollaborator() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findCollaboratorAssignments(alice.getId(), null,
                null, 0);

        assertThat(assignments.planned()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Nantes - Graslin");
        assertThat(assignments.current()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Bordeaux - Lac");
        assertThat(assignments.history()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Paris - Bastille", "WacDO Lille - Vieux-Lille",
                        "WacDO Bordeaux - Lac", "WacDO Lille - Vieux-Lille");
    }

    /**
     * The criterion of the job position filters the three series at once: it is the title of the
     * chosen position, compared while ignoring the case and the accents.
     */
    @Test
    void filtersTheAssignmentsOfTheSheetOnTheJobPosition() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findCollaboratorAssignments(alice.getId(),
                "Responsable de Quart", null, 0);

        assertThat(assignments.history()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Bordeaux - Lac");
        assertThat(assignments.current()).isEmpty();
        assertThat(assignments.planned()).isEmpty();
    }

    /**
     * The criterion of the start date keeps the assignments that started on that day or after.
     */
    @Test
    void filtersTheAssignmentsOfTheSheetOnTheStartDate() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findCollaboratorAssignments(alice.getId(), null,
                LocalDate.of(2021, 1, 1), 0);

        assertThat(assignments.history()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Paris - Bastille", "WacDO Lille - Vieux-Lille");
    }

    /**
     * The criteria of the sheet combine: an empty criterion is ignored.
     */
    @Test
    void ignoresTheBlankCriteriaOfTheSheet() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findCollaboratorAssignments(alice.getId(), "  ", null,
                0);

        assertThat(assignments.current()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Bordeaux - Lac");
        assertThat(assignments.history()).hasSize(4);
    }

    /**
     * The assignment joins the team in post of the restaurant: it is created, and it has no end
     * date yet.
     */
    @Test
    void createsAnActiveAssignment() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee patate = employeeOf("PATATE");
        JobPosition jobPosition = jobPositionRepository.findAll().getFirst();

        AssignmentSummary created = assignmentService.create(restaurant, patate.getId(), jobPosition.getId(),
                LocalDate.of(2026, 2, 1));

        assertThat(created.employeeLastName()).isEqualTo("PATATE");
        assertThat(created.employeeFirstName()).isEqualTo("Pierre");
        assertThat(created.jobPositionTitle()).isEqualTo("Équipier polyvalent");
        assertThat(created.startDate()).isEqualTo(LocalDate.of(2026, 2, 1));

        Assignment saved = assignmentRepository.findById(created.id()).orElseThrow();
        assertThat(saved.getEndDate()).isNull();
        assertThat(saved.getRestaurant().getId()).isEqualTo(restaurant);
    }

    /**
     * A restaurant that does not exist has no team to complete.
     */
    @Test
    void refusesAnUnknownRestaurant() {
        assertThatThrownBy(() -> assignmentService.create(999L, employeeOf("PATATE").getId(), jobPositionId(),
                LocalDate.of(2026, 2, 1)))
                .isInstanceOf(RestaurantNotFoundException.class);
    }

    /**
     * A restaurant that has left the network cannot receive a new collaborator.
     */
    @Test
    void refusesASoftDeletedRestaurant() {
        Restaurant restaurant = restaurantRepository.findAll().stream()
                .filter(candidate -> "WacDO Lille - Vieux-Lille".equals(candidate.getName())).findFirst().orElseThrow();
        restaurant.setDeletedAt(LocalDateTime.now());
        restaurantRepository.saveAndFlush(restaurant);

        assertThatThrownBy(() -> assignmentService.create(restaurant.getId(), employeeOf("PATATE").getId(),
                jobPositionId(), LocalDate.of(2026, 2, 1)))
                .isInstanceOf(RestaurantNotFoundException.class);
    }

    /**
     * A collaborator who does not exist cannot be assigned.
     */
    @Test
    void refusesAnUnknownCollaborator() {
        assertThatThrownBy(() -> assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"), 999L,
                jobPositionId(), LocalDate.of(2026, 2, 1)))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    /**
     * A collaborator who has left the company cannot be assigned.
     */
    @Test
    void refusesASoftDeletedCollaborator() {
        Employee patate = employeeOf("PATATE");
        patate.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(patate);

        assertThatThrownBy(() -> assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"), patate.getId(),
                jobPositionId(), LocalDate.of(2026, 2, 1)))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    /**
     * A job position that does not exist cannot be assigned.
     */
    @Test
    void refusesAnUnknownJobPosition() {
        assertThatThrownBy(() -> assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"),
                employeeOf("PATATE").getId(), 999L, LocalDate.of(2026, 2, 1)))
                .isInstanceOf(JobPositionNotFoundException.class);
    }

    /**
     * An assignment starts on a day: a row without one would not say when the collaborator
     * joined the restaurant.
     */
    @Test
    void refusesAMissingStartDate() {
        assertThatThrownBy(() -> assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"),
                employeeOf("PATATE").getId(), jobPositionId(), null))
                .isInstanceOf(MissingStartDateException.class);
    }

    /**
     * A collaborator cannot be in post before the day he joined the company.
     */
    @Test
    void refusesAStartDateBeforeTheHireDate() {
        Employee patate = employeeOf("PATATE");

        assertThatThrownBy(() -> assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"), patate.getId(),
                jobPositionId(), LocalDate.of(2026, 1, 9)))
                .isInstanceOf(StartDateBeforeHireDateException.class)
                .hasMessageContaining("PATATE Pierre")
                .hasMessageContaining("10/01/2026");
    }

    /**
     * The day the collaborator was hired is a valid beginning.
     */
    @Test
    void acceptsAStartDateOnTheHireDate() {
        Employee patate = employeeOf("PATATE");

        AssignmentSummary created = assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"),
                patate.getId(), jobPositionId(), patate.getHireDate());

        assertThat(created.startDate()).isEqualTo(LocalDate.of(2026, 1, 10));
    }

    /**
     * A collaborator may hold several assignments at the same time: the administrator stays
     * free to organise the team the way he wants.
     */
    @Test
    void letsACollaboratorHoldTwoAssignments() {
        Employee patate = employeeOf("PATATE");

        assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"), patate.getId(), jobPositionId(),
                LocalDate.of(2026, 2, 1));
        AssignmentSummary second = assignmentService.create(restaurantId("WacDO Bordeaux - Lac"), patate.getId(),
                jobPositionId(), LocalDate.of(2026, 3, 1));

        assertThat(second.employeeLastName()).isEqualTo("PATATE");
    }

    /**
     * A collaborator is in post in a restaurant once: a second assignment in the same restaurant
     * is refused.
     */
    @Test
    void refusesASecondAssignmentInTheSameRestaurant() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");
        Employee alice = employeeOf("LAITUE");

        assertThatThrownBy(() -> assignmentService.create(restaurant, alice.getId(), jobPositionId(),
                LocalDate.of(2026, 2, 1)))
                .isInstanceOf(DuplicateAssignmentException.class)
                .hasMessageContaining("LAITUE Alice")
                .hasMessageContaining("WacDO Bordeaux - Lac");
    }

    /**
     * A rotation is not a duplicate: the assignment that ended leaves the collaborator free to
     * come back to the restaurant.
     */
    @Test
    void acceptsANewAssignmentAfterThePreviousOneEnded() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee alice = employeeOf("LAITUE");

        // Alice worked in that restaurant twice, and both assignments ended.
        AssignmentSummary created = assignmentService.create(restaurant, alice.getId(), jobPositionId(),
                LocalDate.of(2026, 2, 1));

        assertThat(created.employeeLastName()).isEqualTo("LAITUE");
    }

    /**
     * The identifier of a job position.
     *
     * @return the identifier of the first job position
     */
    private Long jobPositionId() {
        return jobPositionRepository.findAll().getFirst().getId();
    }

    /**
     * A rotation may be prepared in advance: the assignment that ends in the future releases the
     * restaurant on the day it ends, and the collaborator comes back the day after.
     */
    @Test
    void acceptsARotationPreparedInAdvance() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurant);

        // The administrator closes the assignment: the collaborator leaves in two months.
        LocalDate endDate = LocalDate.now().plusMonths(2);
        assignmentService.edit(frite.getId(), assignment.getId(), assignment.getJobPosition().getId(),
                assignment.getStartDate(), endDate);

        // And he comes back the day after.
        AssignmentSummary rotation = assignmentService.create(restaurant, frite.getId(), jobPositionId(),
                endDate.plusDays(1));

        assertThat(rotation.employeeLastName()).isEqualTo("FRITE");
    }

    /**
     * An assignment that has not started yet overlaps the ones that start before it: the
     * collaborator would be twice in the same team.
     */
    @Test
    void refusesAnAssignmentThatOverlapsAPlannedOne() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee vacquin = employeeOf("VACQUIN");

        assertThatThrownBy(() -> assignmentService.create(restaurant, vacquin.getId(), jobPositionId(),
                LocalDate.now()))
                .isInstanceOf(DuplicateAssignmentException.class)
                .hasMessageContaining("VACQUIN");
    }

    /**
     * The team of a restaurant holds the collaborators who are coming: the administrator prepared
     * the rotation in advance.
     */
    @Test
    void keepsTheCollaboratorsWhoAreComingInTheTeam() {
        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurantId("WacDO Lille - Vieux-Lille"),
                null, null, null, 0);

        assertThat(team.getTotalElements()).isEqualTo(2);
        assertThat(team.getContent()).extracting(AssignmentSummary::employeeLastName)
                .containsExactly("FRITE", "VACQUIN");
        assertThat(team.getContent()).extracting(AssignmentSummary::isPlanned).containsExactly(false, true);
    }

    /**
     * The team carries the period of the assignment: the collaborator who leaves the restaurant
     * in the future is still in post, and the administrator sees the day he leaves.
     */
    @Test
    void carriesThePeriodOfTheAssignmentsOfTheTeam() {
        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurantId("WacDO Lille - Vieux-Lille"),
                null, null, null, 0);

        assertThat(team.getContent()).extracting(AssignmentSummary::endDate)
                .containsExactly(LocalDate.now().plusMonths(3).minusDays(1), null);
    }

    /**
     * Closing an assignment writes the day the collaborator leaves the restaurant.
     */
    @Test
    void closesAnAssignment() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurant);

        LocalDate endDate = LocalDate.of(2027, 2, 28);
        assignmentService.edit(frite.getId(), assignment.getId(), assignment.getJobPosition().getId(),
                assignment.getStartDate(), endDate);

        Assignment saved = assignmentRepository.findById(assignment.getId()).orElseThrow();
        assertThat(saved.getEndDate()).isEqualTo(endDate);
    }

    /**
     * An assignment is a period: it cannot end before it starts.
     */
    @Test
    void refusesAnEndDateBeforeTheStartDate() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurant);

        assertThatThrownBy(() -> assignmentService.edit(frite.getId(), assignment.getId(),
                assignment.getJobPosition().getId(), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 2, 28)))
                .isInstanceOf(EndDateBeforeStartDateException.class);
    }

    /**
     * An assignment that is over is the history of the collaborator: the history is read-only.
     */
    @Test
    void refusesToEditAnAssignmentThatIsOver() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee alice = employeeOf("LAITUE");
        Assignment assignment = assignmentOf(alice, restaurant);

        // Alice worked in that restaurant twice, and both assignments ended.
        assertThatThrownBy(() -> assignmentService.edit(alice.getId(), assignment.getId(),
                assignment.getJobPosition().getId(), assignment.getStartDate(), LocalDate.now().plusYears(1)))
                .isInstanceOf(ClosedAssignmentException.class);
    }

    /**
     * The assignment handed to the edition screen carries the collaborator and the restaurant it
     * belongs to, and the fields the administrator changes.
     */
    @Test
    void returnsTheEditableAssignment() {
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurantId("WacDO Lille - Vieux-Lille"));

        EditableAssignment editable = assignmentService.findEditable(frite.getId(), assignment.getId());

        assertThat(editable.id()).isEqualTo(assignment.getId());
        assertThat(editable.employeeName()).isEqualTo("FRITE Julie");
        assertThat(editable.restaurantName()).isEqualTo("WacDO Lille - Vieux-Lille");
        assertThat(editable.jobPositionId()).isEqualTo(assignment.getJobPosition().getId());
        assertThat(editable.jobPositionTitle()).isEqualTo(assignment.getJobPosition().getTitle());
        assertThat(editable.startDate()).isEqualTo(LocalDate.of(2023, 9, 1));
        assertThat(editable.endDate()).isEqualTo(LocalDate.now().plusMonths(3).minusDays(1));
        assertThat(editable.state()).isEqualTo(AssignmentState.ONGOING);
    }

    /**
     * An assignment that does not exist has no edition screen.
     */
    @Test
    void refusesAnUnknownEditableAssignment() {
        assertThatThrownBy(() -> assignmentService.findEditable(employeeOf("LAITUE").getId(), 999999L))
                .isInstanceOf(AssignmentNotFoundException.class);
    }

    /**
     * The assignment of another collaborator does not exist for the one whose screen asked for
     * it: the identifier of the collaborator is part of the rule.
     */
    @Test
    void refusesTheEditableAssignmentOfAnotherCollaborator() {
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurantId("WacDO Lille - Vieux-Lille"));

        assertThatThrownBy(() -> assignmentService.findEditable(employeeOf("LAITUE").getId(), assignment.getId()))
                .isInstanceOf(AssignmentNotFoundException.class);
    }

    /**
     * An assignment that is over is the history of the collaborator: it has no edition screen
     * either.
     */
    @Test
    void refusesAnEndedEditableAssignment() {
        Employee alice = employeeOf("LAITUE");
        Assignment assignment = assignmentOf(alice, restaurantId("WacDO Lille - Vieux-Lille"));

        assertThatThrownBy(() -> assignmentService.findEditable(alice.getId(), assignment.getId()))
                .isInstanceOf(ClosedAssignmentException.class);
    }

    /**
     * An assignment that does not exist cannot be edited.
     */
    @Test
    void refusesToEditAnUnknownAssignment() {
        assertThatThrownBy(() -> assignmentService.edit(employeeOf("FRITE").getId(), 999999L, jobPositionId(),
                LocalDate.of(2026, 1, 1), null))
                .isInstanceOf(AssignmentNotFoundException.class);
    }

    /**
     * A job position that does not exist cannot be taken by the edition.
     */
    @Test
    void refusesToEditWithAnUnknownJobPosition() {
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurantId("WacDO Lille - Vieux-Lille"));

        assertThatThrownBy(() -> assignmentService.edit(frite.getId(), assignment.getId(), 999999L,
                assignment.getStartDate(), null))
                .isInstanceOf(JobPositionNotFoundException.class);
    }

    /**
     * The edited assignment cannot be moved before the hire date of the collaborator.
     */
    @Test
    void refusesToEditBeforeTheHireDate() {
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurantId("WacDO Lille - Vieux-Lille"));

        assertThatThrownBy(() -> assignmentService.edit(frite.getId(), assignment.getId(),
                assignment.getJobPosition().getId(), LocalDate.of(2020, 1, 1), null))
                .isInstanceOf(StartDateBeforeHireDateException.class);
    }

    /**
     * Extending an assignment over a later one of the same collaborator in the same restaurant
     * would put him twice in the team.
     */
    @Test
    void refusesToEditOverAnotherAssignment() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurant);

        Restaurant lille = restaurantRepository.findById(restaurant).orElseThrow();
        JobPosition jobPosition = jobPositionRepository.findById(jobPositionId()).orElseThrow();
        assignmentRepository.saveAndFlush(assignment(frite, lille, jobPosition,
                LocalDate.now().plusMonths(6), null));

        assertThatThrownBy(() -> assignmentService.edit(frite.getId(), assignment.getId(),
                assignment.getJobPosition().getId(), assignment.getStartDate(), LocalDate.now().plusYears(1)))
                .isInstanceOf(DuplicateAssignmentException.class);
    }

    /**
     * An edition without an end date keeps the assignment open.
     */
    @Test
    void editsAnAssignmentWithoutAnEndDate() {
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurantId("WacDO Lille - Vieux-Lille"));

        assignmentService.edit(frite.getId(), assignment.getId(), assignment.getJobPosition().getId(),
                assignment.getStartDate(), null);

        Assignment saved = assignmentRepository.findById(assignment.getId()).orElseThrow();
        assertThat(saved.getEndDate()).isNull();
    }

    /**
     * The assignment of a collaborator in a restaurant.
     *
     * @param employee     the collaborator
     * @param restaurantId identifier of the restaurant
     * @return the assignment
     */
    private Assignment assignmentOf(Employee employee, Long restaurantId) {
        return assignmentRepository.findAll(AssignmentSpecifications.forEmployee(employee.getId())
                .and(AssignmentSpecifications.forRestaurant(restaurantId)))
                .getFirst();
    }

    private Restaurant restaurant(String name) {
        Restaurant restaurant = new Restaurant();
        restaurant.setName(name);
        restaurant.setAddress("1 Rue du Test");
        restaurant.setPostalCode("75000");
        restaurant.setCity("Testville");
        return restaurantRepository.saveAndFlush(restaurant);
    }

    private static Employee employee(String lastName, String firstName) {
        Employee employee = new Employee();
        employee.setLastName(lastName);
        employee.setFirstName(firstName);
        employee.setEmail(lastName.toLowerCase() + "." + firstName.toLowerCase() + "@wacdo.fr");
        employee.setHireDate(LocalDate.of(2024, 1, 1));
        return employee;
    }

    private static Assignment assignment(Employee employee, Restaurant restaurant, JobPosition jobPosition,
            LocalDate startDate, LocalDate endDate) {
        Assignment assignment = new Assignment();
        assignment.setEmployee(employee);
        assignment.setRestaurant(restaurant);
        assignment.setJobPosition(jobPosition);
        assignment.setStartDate(startDate);
        assignment.setEndDate(endDate);
        return assignment;
    }
}
