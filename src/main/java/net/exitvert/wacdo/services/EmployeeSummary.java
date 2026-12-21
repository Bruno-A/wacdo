package net.exitvert.wacdo.services;

import java.time.LocalDate;

import net.exitvert.wacdo.models.Employee;

/**
 * Lightweight view of a collaborator handed over to the controllers.
 */
public record EmployeeSummary(Long id, String lastName, String firstName, String email,
        LocalDate hireDate, boolean admin) {

    /**
     * The view of a collaborator.
     *
     * @param employee the collaborator to read
     * @return the view of the collaborator
     */
    public static EmployeeSummary from(Employee employee) {
        return new EmployeeSummary(employee.getId(), employee.getLastName(), employee.getFirstName(),
                employee.getEmail(), employee.getHireDate(), employee.isAdmin());
    }
}
