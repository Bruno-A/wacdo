package net.exitvert.wacdo.configurations;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import net.exitvert.wacdo.models.Role;

class AuthenticatedRoleTests {

    @Test
    void readsTheRoleOfTheConnectedUser() {
        var authentication = new UsernamePasswordAuthenticationToken("alice.laitue@wacdo.fr", "wacdo",
                List.of(new SimpleGrantedAuthority("ROLE_COLLAB")));

        assertThat(AuthenticatedRole.of(authentication)).contains(Role.COLLAB);
    }

    @Test
    void readsTheRoleOfAnAdministrator() {
        var authentication = new UsernamePasswordAuthenticationToken("ronald.mcroy@wacdo.fr", "wacdo",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        assertThat(AuthenticatedRole.of(authentication)).contains(Role.ADMIN);
    }

    @Test
    void readsNoRoleFromAnAnonymousVisitor() {
        var authentication = new AnonymousAuthenticationToken("key", "anonymousUser",
                List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));

        assertThat(AuthenticatedRole.of(authentication)).isEmpty();
    }

    @Test
    void readsNoRoleWhenNobodyIsConnected() {
        assertThat(AuthenticatedRole.of(null)).isEmpty();
    }

    @Test
    void readsTheRoleFromAnAuthorityWithoutThePrefix() {
        var authentication = new UsernamePasswordAuthenticationToken("ronald.mcroy@wacdo.fr", "wacdo",
                List.of(new SimpleGrantedAuthority("ADMIN")));

        assertThat(AuthenticatedRole.of(authentication)).contains(Role.ADMIN);
    }

    @Test
    void readsNoRoleFromAnAuthorityThatNamesNoRole() {
        var authentication = new UsernamePasswordAuthenticationToken("alice.laitue@wacdo.fr", "wacdo",
                List.of(new SimpleGrantedAuthority("ROLE_SOMETHING_ELSE")));

        assertThat(AuthenticatedRole.of(authentication)).isEmpty();
    }
}
