package net.exitvert.wacdo.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.Employee;

@SpringBootTest
@Transactional
class AssignmentRepositoryTests {

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void demoDataIsSeededInDevelopment() {
        assertThat(assignmentRepository.count()).isEqualTo(24);
    }

    @Test
    void filtersOnTheRestaurantAndOnTheRunningAssignments() {
        Specification<Assignment> filters = AssignmentSpecifications.forRestaurant(1L)
                .and(AssignmentSpecifications.notEnded(LocalDate.now()))
                .and(AssignmentSpecifications.sortByEmployeeName());

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 20)))
                .extracting(assignment -> assignment.getEmployee().getLastName())
                .containsExactly("BLANC", "CHEVALIER", "DURAND", "FONTAINE", "GAUTHIER", "GIRARD", "LEFEBVRE",
                        "MCROY", "MERCIER", "MOREAU", "ROUSSEAU");
    }

    @Test
    void leavesTheSoftDeletedCollaboratorsOut() {
        Employee mcroi = employeeRepository.findAll().stream()
                .filter(employee -> "MCROY".equals(employee.getLastName())).findFirst().orElseThrow();
        mcroi.setDeletedAt(LocalDateTime.now());
        employeeRepository.saveAndFlush(mcroi);

        Specification<Assignment> filters = AssignmentSpecifications.forRestaurant(1L)
                .and(AssignmentSpecifications.notEnded(LocalDate.now()))
                .and(AssignmentSpecifications.employeeNotDeleted());

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 10)))
                .extracting(assignment -> assignment.getEmployee().getLastName())
                .doesNotContain("MCROY")
                .hasSize(10);
    }

    @Test
    void filtersOnTheCollaboratorAndOnTheJobPosition() {
        Specification<Assignment> byCollaborator = AssignmentSpecifications.forRestaurant(2L)
                .and(AssignmentSpecifications.employeeNameContains("laitue"));
        Specification<Assignment> byJobPosition = AssignmentSpecifications.forRestaurant(2L)
                .and(AssignmentSpecifications.jobPositionIs("equipier polyvalent"));

        assertThat(assignmentRepository.findAll(byCollaborator, PageRequest.of(0, 10))).hasSize(2);
        assertThat(assignmentRepository.findAll(byJobPosition, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void filtersOnTheStartDate() {
        Specification<Assignment> filters = AssignmentSpecifications.forRestaurant(2L)
                .and(AssignmentSpecifications.startedOnOrAfter(LocalDate.of(2025, 1, 1)));

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    @Test
    void fetchesTheTeamWithoutDuplicatingTheAssignments() {
        Specification<Assignment> filters = AssignmentSpecifications.forRestaurant(1L)
                .and(AssignmentSpecifications.notEnded(LocalDate.now()))
                .and(AssignmentSpecifications.withTeam());

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 20))).hasSize(11);
    }

    @Test
    void filtersOnTheCityOfTheRestaurant() {
        Specification<Assignment> filters = AssignmentSpecifications.cityContains("paris");

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 20))).hasSize(16);
        assertThat(assignmentRepository.findAll(AssignmentSpecifications.cityContains("lille"),
                PageRequest.of(0, 20))).hasSize(4);
        assertThat(assignmentRepository.findAll(AssignmentSpecifications.cityContains("nantes"),
                PageRequest.of(0, 20))).hasSize(1);
    }

    @Test
    void filtersOnTheNameOfTheRestaurant() {
        Specification<Assignment> filters = AssignmentSpecifications.restaurantNameContains("bastille");

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 20))).hasSize(16);
        assertThat(assignmentRepository.findAll(AssignmentSpecifications.restaurantNameContains("vieux-lille"),
                PageRequest.of(0, 20))).hasSize(4);
    }

    @Test
    void filtersOnTheEndDate() {
        Specification<Assignment> filters = AssignmentSpecifications.endedOnOrBefore(LocalDate.of(2020, 1, 3));

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 20))).hasSize(1);

        Specification<Assignment> all = AssignmentSpecifications.endedOnOrBefore(LocalDate.of(2030, 1, 1));

        assertThat(assignmentRepository.findAll(all, PageRequest.of(0, 20))).hasSize(10);
    }

    @Test
    void ignoresTheEmptyCriteria() {
        Specification<Assignment> filters = AssignmentSpecifications.cityContains(null)
                .and(AssignmentSpecifications.restaurantNameContains(" "))
                .and(AssignmentSpecifications.endedOnOrBefore(null));

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 30))).hasSize(24);
    }

    @Test
    void fetchesEveryAssociationWithoutDuplicatingTheAssignments() {
        Specification<Assignment> filters = AssignmentSpecifications.withAllAssociations();

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 30))).hasSize(24);
    }

    @Test
    void sortsOnTheStartDateAndBreaksTheTiesOnTheIdentifier() {
        Specification<Assignment> filters = AssignmentSpecifications.sortByStartDateDescendingThenId();

        List<Assignment> assignments = assignmentRepository.findAll(filters, PageRequest.of(0, 3)).getContent();

        // The three assignments that have not started yet come first, the most recent one first.
        assertThat(assignments.get(0).getStartDate()).isAfter(assignments.get(2).getStartDate());

        // The two of them that start on the same day keep the order of their identifiers.
        assertThat(assignments.get(0).getStartDate()).isEqualTo(assignments.get(1).getStartDate());
        assertThat(assignments.get(0).getId()).isLessThan(assignments.get(1).getId());
    }
}
