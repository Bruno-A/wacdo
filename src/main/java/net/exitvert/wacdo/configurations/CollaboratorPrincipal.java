package net.exitvert.wacdo.configurations;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import net.exitvert.wacdo.models.Role;

/**
 * The collaborator connected to the application, as the session holds him.
 *
 * <p>Spring Security keeps the connected user in the session, and this is what it keeps: the
 * identifier of the collaborator, his email and his role. The identifier is what the screens
 * about "the connected collaborator" need — his own assignments, his own detail — and it is
 * the only stable key: the email is the name of the connection and can change, the role is
 * decided by the session that was opened.
 *
 * <p>The name of the collaborator is deliberately **not** here: it changes, and the session
 * would keep the old one until the next connection. A screen that displays it reads it in the
 * database.
 *
 * <p>The password is the hash read from the database. It is never displayed, and the
 * {@link #toString()} method leaves it out.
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
     * <p>It is the role of the application, not the authority of Spring Security: the
     * {@code ROLE_} prefix is understood by {@link AuthenticatedRole} and by
     * {@link Role#authority()}, never here.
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
     * <p>It has to stay the email, because the connection is opened with it and because the
     * banner of the application displays it.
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
