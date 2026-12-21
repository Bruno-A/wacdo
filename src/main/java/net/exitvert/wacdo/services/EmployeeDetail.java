package net.exitvert.wacdo.services;

import java.time.LocalDate;
import java.time.LocalDateTime;

import net.exitvert.wacdo.models.Employee;

/**
 * The read model of the collaborator detail screen.
 */
public record EmployeeDetail(Long id, String lastName, String firstName, String email, LocalDate hireDate,
        boolean admin, LocalDateTime createdAt, LocalDateTime updatedAt) {

    /**
     * The view of a collaborator.
     *
     * @param employee the collaborator to read
     * @return the view of the collaborator
     */
    public static EmployeeDetail from(Employee employee) {
        return new EmployeeDetail(employee.getId(), employee.getLastName(), employee.getFirstName(),
                employee.getEmail(), employee.getHireDate(), employee.isAdmin(), employee.getCreatedAt(),
                employee.getUpdatedAt());
    }
}
