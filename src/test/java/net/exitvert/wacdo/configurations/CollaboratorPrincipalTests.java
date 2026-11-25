package net.exitvert.wacdo.configurations;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import net.exitvert.wacdo.models.Role;

class CollaboratorPrincipalTests {

    private static final String HASH = "$2a$10$m39cvqncmLbmP9SWKEeps.eM5elefvx1XfZfcH099AfPqNxrOWhiy";

    @Test
    void carriesTheIdentifierOfTheCollaborator() {
        CollaboratorPrincipal principal = new CollaboratorPrincipal(7L, "alice.laitue@wacdo.fr", Role.COLLAB, HASH);

        assertThat(principal.getId()).isEqualTo(7L);
    }

    /**
     * The name of the connection stays the email: the connection is opened with it, and the
     * banner of the application displays it.
     */
    @Test
    void namesTheConnectionWithTheEmail() {
        CollaboratorPrincipal principal = new CollaboratorPrincipal(7L, "alice.laitue@wacdo.fr", Role.COLLAB, HASH);

        assertThat(principal.getUsername()).isEqualTo("alice.laitue@wacdo.fr");
    }

    /**
     * The authorities are the ones of Spring Security, and they carry the role of the
     * application.
     */
    @Test
    void grantsTheAuthorityOfTheRole() {
        CollaboratorPrincipal principal = new CollaboratorPrincipal(7L, "alice.laitue@wacdo.fr", Role.ADMIN, HASH);

        assertThat(principal.getAuthorities()).extracting(authority -> authority.getAuthority())
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void grantsTheAuthorityOfACollaborator() {
        CollaboratorPrincipal principal = new CollaboratorPrincipal(7L, "alice.laitue@wacdo.fr", Role.COLLAB, HASH);

        assertThat(principal.getAuthorities()).extracting(authority -> authority.getAuthority())
                .containsExactly("ROLE_COLLAB");
    }

    @Test
    void keepsTheHashOfThePassword() {
        CollaboratorPrincipal principal = new CollaboratorPrincipal(7L, "alice.laitue@wacdo.fr", Role.COLLAB, HASH);

        assertThat(principal.getPassword()).isEqualTo(HASH);
    }

    /**
     * The hash of the password never reaches a log: the string of the principal leaves it out.
     */
    @Test
    void neverShowsTheHashOfThePassword() {
        CollaboratorPrincipal principal = new CollaboratorPrincipal(7L, "alice.laitue@wacdo.fr", Role.COLLAB, HASH);

        assertThat(principal.toString()).doesNotContain(HASH).contains("alice.laitue@wacdo.fr");
    }

    /**
     * The collaborator is active: the connection was opened with a valid password.
     */
    @Test
    void describesAnActiveCollaborator() {
        CollaboratorPrincipal principal = new CollaboratorPrincipal(7L, "alice.laitue@wacdo.fr", Role.COLLAB, HASH);

        assertThat(principal.isEnabled()).isTrue();
        assertThat(principal.isAccountNonExpired()).isTrue();
        assertThat(principal.isAccountNonLocked()).isTrue();
        assertThat(principal.isCredentialsNonExpired()).isTrue();
    }
}
