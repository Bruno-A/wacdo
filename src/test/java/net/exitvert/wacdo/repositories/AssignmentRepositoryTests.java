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
@Transactional
class AssignmentRepositoryTests {

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void demoDataIsSeededInDevelopment() {
        assertThat(assignmentRepository.count()).isEqualTo(22);
    }

    /**
     * The team of the restaurant of Paris - Bastille holds eleven collaborators, so the listing
     * of the team spans two pages.
     */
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

    /**
     * A collaborator who has left the company is not in post any more.
     */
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

    /**
     * The filters look at the collaborator and at the job position, and they ignore the case and
     * the accents.
     *
     * <p>Alice LAITUE has two assignments in the restaurant of Bordeaux - Lac: the one she is
     * in, and the rotation she did there before.
     */
    @Test
    void filtersOnTheCollaboratorAndOnTheJobPosition() {
        Specification<Assignment> byCollaborator = AssignmentSpecifications.forRestaurant(2L)
                .and(AssignmentSpecifications.employeeNameContains("laitue"));
        Specification<Assignment> byJobPosition = AssignmentSpecifications.forRestaurant(2L)
                .and(AssignmentSpecifications.jobPositionContains("equipier"));

        assertThat(assignmentRepository.findAll(byCollaborator, PageRequest.of(0, 10))).hasSize(2);
        assertThat(assignmentRepository.findAll(byJobPosition, PageRequest.of(0, 10))).hasSize(1);
    }

    /**
     * The start date criterion keeps the assignments that started on that date or later.
     */
    @Test
    void filtersOnTheStartDate() {
        Specification<Assignment> filters = AssignmentSpecifications.forRestaurant(2L)
                .and(AssignmentSpecifications.startedOnOrAfter(LocalDate.of(2025, 1, 1)));

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 10))).hasSize(1);
    }

    /**
     * Fetching the collaborator and the job position does not duplicate the assignments.
     */
    @Test
    void fetchesTheTeamWithoutDuplicatingTheAssignments() {
        Specification<Assignment> filters = AssignmentSpecifications.forRestaurant(1L)
                .and(AssignmentSpecifications.notEnded(LocalDate.now()))
                .and(AssignmentSpecifications.withTeam());

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 20))).hasSize(11);
    }
}
