package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Employee;

/**
 * Lightweight view of a collaborator handed over to the controllers.
 *
 * <p>Like {@link RestaurantSummary}, it keeps the templates away from the JPA entities and only
 * carries the data the listing displays. The password hash is never part of it.
 */
public record EmployeeSummary(Long id, String lastName, String firstName, String email,
        LocalDate hireDate, boolean admin) {

    /**
     * The view of a collaborator.
     *
     * <p>The password hash is never part of it: the templates never read it.
     *
     * @param employee the collaborator to read
     * @return the view of the collaborator
     */
    public static EmployeeSummary from(Employee employee) {
        return new EmployeeSummary(employee.getId(), employee.getLastName(), employee.getFirstName(),
                employee.getEmail(), employee.getHireDate(), employee.isAdmin());
    }
}
