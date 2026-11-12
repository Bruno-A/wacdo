package net.exitvert.wacdo.models;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * A WacDO collaborator.
 */
@Entity
@Getter
@Setter
@Table(name = "employee")
public class Employee extends SoftDeletableEntity {

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "hire_date", nullable = false)
    private LocalDate hireDate;

    /**
     * Grants access to the administration screens. A collaborator without this
     * flag only sees their own assignments.
     */
    @Column(name = "is_admin", nullable = false)
    private boolean isAdmin = false;

    /**
     * BCrypt hash of the login password, {@code null} when the collaborator has
     * no access to the application.
     */
    @Column(name = "password")
    private String password;

}
