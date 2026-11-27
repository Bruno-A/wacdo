package net.exitvert.wacdo.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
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

    /**
     * The email of the collaborator.
     *
     * <p>It is unique among the collaborators that are not soft deleted, but the rule is
     * applied by the application and not by the database: a deleted collaborator does not hold
     * its email any more.
     */
    @Column(name = "email", nullable = false)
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

    /**
     * The assignments of the collaborator, the ones that are still running and the ones that
     * ended.
     *
     * <p>It is the inverse side of the association: the assignment holds the foreign key, and
     * the diagram of the model declares the relation in both directions.
     *
     * <p>The collection is lazy, and no screen walks it: every screen reads its own read
     * model, so the application never runs a query per collaborator.
     */
    @OneToMany(mappedBy = "employee", fetch = FetchType.LAZY)
    private List<Assignment> assignments = new ArrayList<>();

}
