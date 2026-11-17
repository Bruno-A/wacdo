package net.exitvert.wacdo.services;

import net.exitvert.wacdo.models.Employee;
import net.exitvert.wacdo.models.Role;
import net.exitvert.wacdo.repositories.EmployeeRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class EmployeeUserDetailsService implements UserDetailsService {

    private final EmployeeRepository employeeRepository;

    /**
     * Builds the service turning a collaborator into a user.
     *
     * @param employeeRepository the repository of the collaborators
     */
    public EmployeeUserDetailsService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Employee employee = employeeRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .filter(e -> e.getPassword() != null && !e.getPassword().isBlank())
                .orElseThrow(() -> new UsernameNotFoundException("Identifiants invalides"));

        String role = employee.isAdmin() ? Role.ADMIN.name() : Role.COLLAB.name();

        return User.withUsername(employee.getEmail())
                .password(employee.getPassword())
                .roles(role)
                .build();
    }
}
