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
                .and(AssignmentSpecifications.jobPositionIs("equipier polyvalent"));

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

    /**
     * The city criterion looks at the city of the restaurant, and it ignores the case and the
     * accents.
     *
     * <p>The restaurant of Paris - Bastille holds sixteen assignments: the eleven collaborators
     * in post, the assignment Alice LAITUE held there and the four rotations of the past.
     */
    @Test
    void filtersOnTheCityOfTheRestaurant() {
        Specification<Assignment> filters = AssignmentSpecifications.cityContains("paris");

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 20))).hasSize(16);
        assertThat(assignmentRepository.findAll(AssignmentSpecifications.cityContains("lille"),
                PageRequest.of(0, 20))).hasSize(4);
        assertThat(assignmentRepository.findAll(AssignmentSpecifications.cityContains("nantes"),
                PageRequest.of(0, 20))).hasSize(1);
    }

    /**
     * The restaurant criterion looks at the name of the restaurant, and it ignores the case and
     * the accents.
     */
    @Test
    void filtersOnTheNameOfTheRestaurant() {
        Specification<Assignment> filters = AssignmentSpecifications.restaurantNameContains("bastille");

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 20))).hasSize(16);
        assertThat(assignmentRepository.findAll(AssignmentSpecifications.restaurantNameContains("vieux-lille"),
                PageRequest.of(0, 20))).hasSize(4);
    }

    /**
     * The end date criterion keeps the assignments that are over by the given day.
     *
     * <p>An assignment without an end date has not ended yet: it is left out, whatever the given
     * date. Ten assignments of the demo set carry an end date, the fourteen others go on.
     */
    @Test
    void filtersOnTheEndDate() {
        Specification<Assignment> filters = AssignmentSpecifications.endedOnOrBefore(LocalDate.of(2020, 1, 3));

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 20))).hasSize(1);

        Specification<Assignment> all = AssignmentSpecifications.endedOnOrBefore(LocalDate.of(2030, 1, 1));

        assertThat(assignmentRepository.findAll(all, PageRequest.of(0, 20))).hasSize(10);
    }

    /**
     * A criterion that is not given does not filter anything.
     */
    @Test
    void ignoresTheEmptyCriteria() {
        Specification<Assignment> filters = AssignmentSpecifications.cityContains(null)
                .and(AssignmentSpecifications.restaurantNameContains(" "))
                .and(AssignmentSpecifications.endedOnOrBefore(null));

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 30))).hasSize(24);
    }

    /**
     * Fetching the collaborator, the job position and the restaurant does not duplicate the
     * assignments: the three associations point at a single row.
     */
    @Test
    void fetchesEveryAssociationWithoutDuplicatingTheAssignments() {
        Specification<Assignment> filters = AssignmentSpecifications.withAllAssociations();

        assertThat(assignmentRepository.findAll(filters, PageRequest.of(0, 30))).hasSize(24);
    }

    /**
     * The assignments of the network are sorted by their start date, the most recent one first,
     * and the identifier breaks the ties: two assignments that start on the same day keep a
     * stable order, and no row changes from one page to the next.
     */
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
