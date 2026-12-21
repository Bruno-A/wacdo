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

    @Test
    void namesTheConnectionWithTheEmail() {
        CollaboratorPrincipal principal = new CollaboratorPrincipal(7L, "alice.laitue@wacdo.fr", Role.COLLAB, HASH);

        assertThat(principal.getUsername()).isEqualTo("alice.laitue@wacdo.fr");
    }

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

    @Test
    void neverShowsTheHashOfThePassword() {
        CollaboratorPrincipal principal = new CollaboratorPrincipal(7L, "alice.laitue@wacdo.fr", Role.COLLAB, HASH);

        assertThat(principal.toString()).doesNotContain(HASH).contains("alice.laitue@wacdo.fr");
    }

    @Test
    void describesAnActiveCollaborator() {
        CollaboratorPrincipal principal = new CollaboratorPrincipal(7L, "alice.laitue@wacdo.fr", Role.COLLAB, HASH);

        assertThat(principal.isEnabled()).isTrue();
        assertThat(principal.isAccountNonExpired()).isTrue();
        assertThat(principal.isAccountNonLocked()).isTrue();
        assertThat(principal.isCredentialsNonExpired()).isTrue();
    }
}
