package net.exitvert.wacdo.repositories;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import net.exitvert.wacdo.models.Employee;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    /**
     * The collaborator carrying the given email, when the row is not soft deleted.
     *
     * @param email the email of the collaborator
     * @return the collaborator, or an empty optional when nobody carries that email
     */
    Optional<Employee> findByEmailIgnoreCaseAndDeletedAtIsNull(String email);
}
