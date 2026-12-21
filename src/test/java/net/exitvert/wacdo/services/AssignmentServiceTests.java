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

    @Test
    void splitsTheTeamAcrossPages() {
        Long restaurant = restaurantId("WacDO Paris - Bastille");

        Page<AssignmentSummary> first = assignmentService.findActiveTeam(restaurant, null, null, null, 0);
        Page<AssignmentSummary> second = assignmentService.findActiveTeam(restaurant, null, null, null, 1);

        assertThat(first.getContent()).hasSize(10);
        assertThat(second.getContent()).hasSize(1);
        assertThat(second.getContent()).extracting(AssignmentSummary::employeeLastName).containsExactly("ROUSSEAU");
    }

    @Test
    void leavesTheEndedAssignmentsOutOfTheTeam() {
        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurantId("WacDO Paris - Bastille"), null,
                null, null, 0);

        assertThat(team.getContent()).extracting(AssignmentSummary::employeeLastName).doesNotContain("LAITUE");
    }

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

    @Test
    void filtersOnTheNameOfTheCollaborator() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurant, "Laitue", null, null, 0);

        assertThat(team.getContent()).extracting(AssignmentSummary::employeeFirstName).containsExactly("Alice");
    }

    @Test
    void filtersOnTheFirstNameOfTheCollaborator() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurant, "Alice", null, null, 0);

        assertThat(team.getContent()).hasSize(1);
    }

    @Test
    void filtersOnTheJobPositionIgnoringTheAccents() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurant, null, "Equipier polyvalent",
                null, 0);

        assertThat(team.getContent()).extracting(AssignmentSummary::jobPositionTitle)
                .containsExactly("Équipier polyvalent");
    }

    @Test
    void doesNotMatchAPartOfTheTitleOfAJobPosition() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        assertThat(assignmentService.findActiveTeam(restaurant, null, "equipier", null, 0).getContent())
                .isEmpty();
    }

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

    @Test
    void returnsEveryAssignmentOfTheNetwork() {
        Page<NetworkAssignmentSummary> assignments = assignmentService.findNetworkAssignments(null, null, null, null,
                null, null, 0);

        assertThat(assignments.getTotalElements()).isEqualTo(24);
        assertThat(assignments.getTotalPages()).isEqualTo(3);
        assertThat(assignments.getContent()).hasSize(10);
    }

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

    @Test
    void combinesTheCriteriaOfTheNetwork() {
        assertThat(assignmentService.findNetworkAssignments(null, null, null, null, "paris", null, 0)
                .getTotalElements()).isEqualTo(16);
        assertThat(assignmentService.findNetworkAssignments(null, "Responsable de Quart", null, null, "paris", null, 0)
                .getTotalElements()).isEqualTo(6);
        assertThat(assignmentService.findNetworkAssignments(null, "Responsable de Quart", null, null, "nantes", null, 0)
                .getContent()).isEmpty();
    }

    @Test
    void filtersTheNetworkIgnoringTheCaseAndTheAccents() {
        assertThat(assignmentService.findNetworkAssignments(null, "Equipier polyvalent", null, null, "BORDEAUX", "lac", 0)
                .getTotalElements()).isEqualTo(1);
    }

    @Test
    void filtersTheNetworkOnTheCollaborator() {
        Page<NetworkAssignmentSummary> assignments = assignmentService.findNetworkAssignments("laitue", null,
                null, null, null, null, 0);

        assertThat(assignments.getTotalElements()).isEqualTo(6);
        assertThat(assignments.getContent()).extracting(NetworkAssignmentSummary::employeeLastName)
                .containsOnly("LAITUE");
    }

    @Test
    void filtersTheNetworkOnTheFirstNameOfTheCollaborator() {
        Page<NetworkAssignmentSummary> assignments = assignmentService.findNetworkAssignments("alice", null,
                null, null, null, null, 0);

        assertThat(assignments.getTotalElements()).isEqualTo(6);
    }

    @Test
    void combinesTheCollaboratorWithTheOtherCriteria() {
        assertThat(assignmentService.findNetworkAssignments("laitue", null, null, null, "nantes", null, 0)
                .getTotalElements()).isEqualTo(1);
        assertThat(assignmentService.findNetworkAssignments("laitue", null, null, null, "paris", null, 0)
                .getTotalElements()).isEqualTo(1);
        assertThat(assignmentService.findNetworkAssignments("laitue", null, null, null, "tours", null, 0)
                .getContent()).isEmpty();
    }

    @Test
    void leavesTheRunningAssignmentsOutOfTheEndDateCriterion() {
        assertThat(assignmentService.findNetworkAssignments(null, null, null, LocalDate.of(2024, 12, 31), null, null, 0)
                .getTotalElements()).isEqualTo(7);
    }

    @Test
    void sortsTheAssignmentsOfTheNetworkByTheStartDate() {
        List<NetworkAssignmentSummary> assignments = assignmentService
                .findNetworkAssignments(null, null, null, null, null, null, 0).getContent();

        assertThat(assignments).extracting(NetworkAssignmentSummary::startDate)
                .isSortedAccordingTo(Comparator.<LocalDate>reverseOrder());
    }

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

    private Long restaurantId(String name) {
        return restaurantRepository.findAll().stream()
                .filter(restaurant -> name.equals(restaurant.getName())).findFirst().orElseThrow().getId();
    }

    private Employee employeeOf(String lastName) {
        return employeeRepository.findAll().stream()
                .filter(employee -> lastName.equals(employee.getLastName())).findFirst().orElseThrow();
    }

    @Test
    void returnsTheAssignmentsOfTheCollaborator() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findMyAssignments(alice.getId(), 0);

        assertThat(assignments.planned()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Nantes - Graslin");
        assertThat(assignments.planned()).extracting(CollaboratorAssignmentSummary::state)
                .containsExactly(AssignmentState.PLANNED);
        assertThat(assignments.planned()).extracting(CollaboratorAssignmentSummary::startDate)
                .containsExactly(LocalDate.now().plusMonths(2));
        assertThat(assignments.current()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Bordeaux - Lac");
        assertThat(assignments.history()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Paris - Bastille", "WacDO Lille - Vieux-Lille",
                        "WacDO Bordeaux - Lac", "WacDO Lille - Vieux-Lille");
        assertThat(assignments.history()).extracting(CollaboratorAssignmentSummary::endDate)
                .containsExactly(LocalDate.of(2024, 12, 31), LocalDate.of(2022, 6, 19),
                        LocalDate.of(2021, 2, 26), LocalDate.of(2020, 1, 3));

        CollaboratorAssignmentSummary current = assignments.current().getFirst();
        assertThat(current.restaurantCity()).isEqualTo("Bordeaux");
        assertThat(current.jobPositionTitle()).isEqualTo("Équipier polyvalent");
        assertThat(current.startDate()).isEqualTo(LocalDate.of(2025, 2, 1));
        assertThat(current.endDate()).isEqualTo(LocalDate.now().plusMonths(2).minusDays(1));
        assertThat(current.state()).isEqualTo(AssignmentState.ONGOING);
    }

    @Test
    void holdsTheAssignmentsThatHaveNotStartedYet() {
        CollaboratorAssignments assignments = assignmentService.findMyAssignments(employeeOf("FRITE").getId(), 0);

        assertThat(assignments.planned()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Tours - Plumereau");
        assertThat(assignments.current()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Lille - Vieux-Lille");
        assertThat(assignments.history()).isEmpty();
    }

    @Test
    void returnsNothingForACollaboratorWithoutAssignment() {
        Employee patate = employeeOf("PATATE");

        CollaboratorAssignments assignments = assignmentService.findMyAssignments(patate.getId(), 0);

        assertThat(assignments.current()).isEmpty();
        assertThat(assignments.history()).isEmpty();
    }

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

    @Test
    void filtersTheAssignmentsOfTheSheetOnTheStartDate() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findCollaboratorAssignments(alice.getId(), null,
                LocalDate.of(2021, 1, 1), 0);

        assertThat(assignments.history()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Paris - Bastille", "WacDO Lille - Vieux-Lille");
    }

    @Test
    void ignoresTheBlankCriteriaOfTheSheet() {
        Employee alice = employeeOf("LAITUE");

        CollaboratorAssignments assignments = assignmentService.findCollaboratorAssignments(alice.getId(), "  ", null,
                0);

        assertThat(assignments.current()).extracting(CollaboratorAssignmentSummary::restaurantName)
                .containsExactly("WacDO Bordeaux - Lac");
        assertThat(assignments.history()).hasSize(4);
    }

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

    @Test
    void refusesAnUnknownRestaurant() {
        assertThatThrownBy(() -> assignmentService.create(999L, employeeOf("PATATE").getId(), jobPositionId(),
                LocalDate.of(2026, 2, 1)))
                .isInstanceOf(RestaurantNotFoundException.class);
    }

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

    @Test
    void refusesAnUnknownCollaborator() {
        assertThatThrownBy(() -> assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"), 999L,
                jobPositionId(), LocalDate.of(2026, 2, 1)))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void refusesASoftDeletedCollaborator() {
        Employee patate = employeeOf("PATATE");
        patate.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(patate);

        assertThatThrownBy(() -> assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"), patate.getId(),
                jobPositionId(), LocalDate.of(2026, 2, 1)))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void refusesAnUnknownJobPosition() {
        assertThatThrownBy(() -> assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"),
                employeeOf("PATATE").getId(), 999L, LocalDate.of(2026, 2, 1)))
                .isInstanceOf(JobPositionNotFoundException.class);
    }

    @Test
    void refusesAMissingStartDate() {
        assertThatThrownBy(() -> assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"),
                employeeOf("PATATE").getId(), jobPositionId(), null))
                .isInstanceOf(MissingStartDateException.class);
    }

    @Test
    void refusesAStartDateBeforeTheHireDate() {
        Employee patate = employeeOf("PATATE");

        assertThatThrownBy(() -> assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"), patate.getId(),
                jobPositionId(), LocalDate.of(2026, 1, 9)))
                .isInstanceOf(StartDateBeforeHireDateException.class)
                .hasMessageContaining("PATATE Pierre")
                .hasMessageContaining("10/01/2026");
    }

    @Test
    void acceptsAStartDateOnTheHireDate() {
        Employee patate = employeeOf("PATATE");

        AssignmentSummary created = assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"),
                patate.getId(), jobPositionId(), patate.getHireDate());

        assertThat(created.startDate()).isEqualTo(LocalDate.of(2026, 1, 10));
    }

    @Test
    void letsACollaboratorHoldTwoAssignments() {
        Employee patate = employeeOf("PATATE");

        assignmentService.create(restaurantId("WacDO Lille - Vieux-Lille"), patate.getId(), jobPositionId(),
                LocalDate.of(2026, 2, 1));
        AssignmentSummary second = assignmentService.create(restaurantId("WacDO Bordeaux - Lac"), patate.getId(),
                jobPositionId(), LocalDate.of(2026, 3, 1));

        assertThat(second.employeeLastName()).isEqualTo("PATATE");
    }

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

    @Test
    void acceptsANewAssignmentAfterThePreviousOneEnded() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee alice = employeeOf("LAITUE");

        // Alice worked in that restaurant twice, and both assignments ended.
        AssignmentSummary created = assignmentService.create(restaurant, alice.getId(), jobPositionId(),
                LocalDate.of(2026, 2, 1));

        assertThat(created.employeeLastName()).isEqualTo("LAITUE");
    }

    private Long jobPositionId() {
        return jobPositionRepository.findAll().getFirst().getId();
    }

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

    @Test
    void refusesAnAssignmentThatOverlapsAPlannedOne() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee vacquin = employeeOf("VACQUIN");

        assertThatThrownBy(() -> assignmentService.create(restaurant, vacquin.getId(), jobPositionId(),
                LocalDate.now()))
                .isInstanceOf(DuplicateAssignmentException.class)
                .hasMessageContaining("VACQUIN");
    }

    @Test
    void keepsTheCollaboratorsWhoAreComingInTheTeam() {
        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurantId("WacDO Lille - Vieux-Lille"),
                null, null, null, 0);

        assertThat(team.getTotalElements()).isEqualTo(2);
        assertThat(team.getContent()).extracting(AssignmentSummary::employeeLastName)
                .containsExactly("FRITE", "VACQUIN");
        assertThat(team.getContent()).extracting(AssignmentSummary::isPlanned).containsExactly(false, true);
    }

    @Test
    void carriesThePeriodOfTheAssignmentsOfTheTeam() {
        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurantId("WacDO Lille - Vieux-Lille"),
                null, null, null, 0);

        assertThat(team.getContent()).extracting(AssignmentSummary::endDate)
                .containsExactly(LocalDate.now().plusMonths(3).minusDays(1), null);
    }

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

    @Test
    void refusesAnEndDateBeforeTheStartDate() {
        Long restaurant = restaurantId("WacDO Lille - Vieux-Lille");
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurant);

        assertThatThrownBy(() -> assignmentService.edit(frite.getId(), assignment.getId(),
                assignment.getJobPosition().getId(), LocalDate.of(2027, 3, 1), LocalDate.of(2027, 2, 28)))
                .isInstanceOf(EndDateBeforeStartDateException.class);
    }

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

    @Test
    void refusesAnUnknownEditableAssignment() {
        assertThatThrownBy(() -> assignmentService.findEditable(employeeOf("LAITUE").getId(), 999999L))
                .isInstanceOf(AssignmentNotFoundException.class);
    }

    @Test
    void refusesTheEditableAssignmentOfAnotherCollaborator() {
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurantId("WacDO Lille - Vieux-Lille"));

        assertThatThrownBy(() -> assignmentService.findEditable(employeeOf("LAITUE").getId(), assignment.getId()))
                .isInstanceOf(AssignmentNotFoundException.class);
    }

    @Test
    void refusesAnEndedEditableAssignment() {
        Employee alice = employeeOf("LAITUE");
        Assignment assignment = assignmentOf(alice, restaurantId("WacDO Lille - Vieux-Lille"));

        assertThatThrownBy(() -> assignmentService.findEditable(alice.getId(), assignment.getId()))
                .isInstanceOf(ClosedAssignmentException.class);
    }

    @Test
    void refusesToEditAnUnknownAssignment() {
        assertThatThrownBy(() -> assignmentService.edit(employeeOf("FRITE").getId(), 999999L, jobPositionId(),
                LocalDate.of(2026, 1, 1), null))
                .isInstanceOf(AssignmentNotFoundException.class);
    }

    @Test
    void refusesToEditWithAnUnknownJobPosition() {
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurantId("WacDO Lille - Vieux-Lille"));

        assertThatThrownBy(() -> assignmentService.edit(frite.getId(), assignment.getId(), 999999L,
                assignment.getStartDate(), null))
                .isInstanceOf(JobPositionNotFoundException.class);
    }

    @Test
    void refusesToEditBeforeTheHireDate() {
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurantId("WacDO Lille - Vieux-Lille"));

        assertThatThrownBy(() -> assignmentService.edit(frite.getId(), assignment.getId(),
                assignment.getJobPosition().getId(), LocalDate.of(2020, 1, 1), null))
                .isInstanceOf(StartDateBeforeHireDateException.class);
    }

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

    @Test
    void editsAnAssignmentWithoutAnEndDate() {
        Employee frite = employeeOf("FRITE");
        Assignment assignment = assignmentOf(frite, restaurantId("WacDO Lille - Vieux-Lille"));

        assignmentService.edit(frite.getId(), assignment.getId(), assignment.getJobPosition().getId(),
                assignment.getStartDate(), null);

        Assignment saved = assignmentRepository.findById(assignment.getId()).orElseThrow();
        assertThat(saved.getEndDate()).isNull();
    }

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
