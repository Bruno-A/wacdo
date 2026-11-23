package net.exitvert.wacdo.services;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.models.Assignment;
import net.exitvert.wacdo.models.Employee;
import net.exitvert.wacdo.models.JobPosition;
import net.exitvert.wacdo.models.Restaurant;
import net.exitvert.wacdo.repositories.AssignmentRepository;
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
     * A French user types "equipier" without the accent and still expects to find the
     * "Équipier polyvalent" positions.
     */
    @Test
    void filtersOnTheJobPositionIgnoringTheAccents() {
        Long restaurant = restaurantId("WacDO Bordeaux - Lac");

        Page<AssignmentSummary> team = assignmentService.findActiveTeam(restaurant, null, "equipier", null, 0);

        assertThat(team.getContent()).extracting(AssignmentSummary::jobPositionTitle)
                .containsExactly("Équipier polyvalent");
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

        assertThat(assignmentService.findActiveTeam(restaurant, "Laitue", "manager", null, 0).getContent()).isEmpty();
        assertThat(assignmentService.findActiveTeam(restaurant, "Laitue", "equipier", null, 0).getContent())
                .hasSize(1);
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
     * The identifier of the restaurant of the given name.
     *
     * @param name the name of the restaurant
     * @return the identifier of the restaurant
     */
    private Long restaurantId(String name) {
        return restaurantRepository.findAll().stream()
                .filter(restaurant -> name.equals(restaurant.getName())).findFirst().orElseThrow().getId();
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
