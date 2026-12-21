package net.exitvert.wacdo.configurations;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import net.exitvert.wacdo.models.Role;

/**
 * The collaborator connected to the application, as the session holds him.
 */
public final class CollaboratorPrincipal implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final Long id;

    private final String email;

    private final Role role;

    private final String passwordHash;

    /**
     * Builds the connected collaborator.
     *
     * @param id           identifier of the collaborator
     * @param email        email of the collaborator, and name of the connection
     * @param role         role of the collaborator in the application
     * @param passwordHash hash of the password of the collaborator
     */
    public CollaboratorPrincipal(Long id, String email, Role role, String passwordHash) {
        this.id = id;
        this.email = email;
        this.role = role;
        this.passwordHash = passwordHash;
    }

    /**
     * The identifier of the connected collaborator.
     *
     * @return the identifier of the collaborator
     */
    public Long getId() {
        return id;
    }

    /**
     * The role of the connected collaborator, as the application names it.
     *
     * @return the role of the collaborator
     */
    public Role getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.authority()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    /**
     * The name of the connection: the email of the collaborator.
     *
     * @return the email of the collaborator
     */
    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String toString() {
        return "CollaboratorPrincipal[id=" + id + ", email=" + email + ", role=" + role + "]";
    }
}
