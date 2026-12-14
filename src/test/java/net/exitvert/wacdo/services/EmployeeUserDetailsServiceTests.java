package net.exitvert.wacdo.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.transaction.annotation.Transactional;

import net.exitvert.wacdo.configurations.CollaboratorPrincipal;
import net.exitvert.wacdo.models.Employee;
import net.exitvert.wacdo.models.Role;
import net.exitvert.wacdo.repositories.EmployeeRepository;

@SpringBootTest
@Transactional
class EmployeeUserDetailsServiceTests {

    @Autowired
    private EmployeeUserDetailsService employeeUserDetailsService;

    @Autowired
    private EmployeeRepository employeeRepository;

    /**
     * The session holds the identifier of the connected collaborator: the screens about him
     * need it, and the email is not a stable key.
     */
    @Test
    void carriesTheIdentifierOfTheCollaborator() {
        UserDetails user = employeeUserDetailsService.loadUserByUsername("alice.laitue@wacdo.fr");

        assertThat(user).isInstanceOf(CollaboratorPrincipal.class);
        assertThat(((CollaboratorPrincipal) user).getId()).isNotNull();
    }

    /**
     * The name of the connection stays the email, because the connection is opened with it.
     */
    @Test
    void namesTheConnectionWithTheEmail() {
        UserDetails user = employeeUserDetailsService.loadUserByUsername("alice.laitue@wacdo.fr");

        assertThat(user.getUsername()).isEqualTo("alice.laitue@wacdo.fr");
    }

    @Test
    void givesTheAdministratorTheAdministratorRole() {
        UserDetails user = employeeUserDetailsService.loadUserByUsername("ronald.mcroy@wacdo.fr");

        assertThat(((CollaboratorPrincipal) user).getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void givesTheCollaboratorTheCollaboratorRole() {
        UserDetails user = employeeUserDetailsService.loadUserByUsername("alice.laitue@wacdo.fr");

        assertThat(((CollaboratorPrincipal) user).getRole()).isEqualTo(Role.COLLAB);
    }

    /**
     * A collaborator who has left the company cannot connect, and neither can a staff member
     * without a password.
     */
    @Test
    void refusesACollaboratorWithoutPassword() {
        assertThatThrownBy(() -> employeeUserDetailsService.loadUserByUsername("pierre.patate@wacdo.fr"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    /**
     * A blank password is no password: it opens no connection either.
     */
    @Test
    void refusesACollaboratorWithABlankPassword() {
        Employee employee = new Employee();
        employee.setLastName("TESTA");
        employee.setFirstName("Blank");
        employee.setEmail("blank.password@wacdo.fr");
        employee.setHireDate(LocalDate.of(2026, 1, 1));
        employee.setPassword("");
        employeeRepository.saveAndFlush(employee);

        assertThatThrownBy(() -> employeeUserDetailsService.loadUserByUsername("blank.password@wacdo.fr"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void refusesAnUnknownEmail() {
        assertThatThrownBy(() -> employeeUserDetailsService.loadUserByUsername("nobody@wacdo.fr"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
