package net.exitvert.wacdo.configurations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * The rules of the application: who may reach which screen, and where a user lands once they
 * are authenticated.
 *
 * <p>The test uses the real configuration and the demo data set. It runs on its own database:
 * the demo script is loaded again by every new context, and it cannot be loaded twice in the
 * same database.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:securitytest;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
class SecurityConfigurationTests {

    private static final String ADMIN_EMAIL = "ronald.mcroy@wacdo.fr";
    private static final String ADMIN_PASSWORD = "wacdo";
    private static final String COLLABORATOR_EMAIL = "alice.laitue@wacdo.fr";
    private static final String COLLABORATOR_PASSWORD = "collaborateur";

    @Autowired
    private MockMvc mockMvc;

    /**
     * The acceptance criteria ask for a clear message when the credentials are wrong.
     */
    @Test
    void explainsThatTheCredentialsAreWrong() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("email", ADMIN_EMAIL)
                        .param("password", "wrong"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        String html = mockMvc.perform(get("/login").param("error", ""))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Email ou mot de passe incorrect");
    }

    /**
     * An administrator is sent to the administration space.
     */
    @Test
    void sendsAnAdministratorToTheAdministrationSpace() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("email", ADMIN_EMAIL)
                        .param("password", ADMIN_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    /**
     * A collaborator is sent to their own assignments.
     */
    @Test
    void sendsACollaboratorToTheirOwnAssignments() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("email", COLLABORATOR_EMAIL)
                        .param("password", COLLABORATOR_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-assignments"));
    }

    /**
     * A collaborator without a password is staff without access to the application: the
     * connection is refused.
     */
    @Test
    void refusesACollaboratorWithoutPassword() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("email", "pierre.patate@wacdo.fr")
                        .param("password", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    /**
     * A request without the CSRF token is refused, even when the credentials are correct.
     */
    @Test
    void refusesARequestWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/login")
                        .param("email", ADMIN_EMAIL)
                        .param("password", ADMIN_PASSWORD))
                .andExpect(status().isForbidden());
    }

    /**
     * An anonymous visitor is sent to the login page.
     */
    @Test
    void sendsAnAnonymousVisitorToTheLoginPage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    /**
     * The administration screens are closed to an anonymous visitor.
     */
    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromEveryScreen() throws Exception {
        for (String path : new String[] { "/", "/restaurants", "/employees", "/job-positions" }) {
            mockMvc.perform(get(path))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));
        }
    }

    /**
     * The login screen itself stays reachable: it is the way in.
     */
    @Test
    void letsTheLoginPageBeReachedWithoutAuthenticating() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
    }

    /**
     * An administrator reaches the administration screens.
     */
    @Test
    void letsAnAdministratorReachTheAdministrationScreens() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/restaurants").session(session))
                .andExpect(status().isOk());
    }

    /**
     * A collaborator does not reach the administration screens: the sections are closed to
     * everybody but the administrators.
     */
    @Test
    void forbidsACollaboratorToReachTheAdministrationScreens() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/restaurants").session(session))
                .andExpect(status().isForbidden());
    }

    /**
     * An unknown page is answered 404 to a connected collaborator: it is neither sent to the
     * login page nor refused as a screen closed to their role. The rendering of the error page
     * itself is the work of the servlet container dispatch to {@code /error}, which MockMvc
     * does not perform.
     */
    @Test
    void answersAnUnknownPageWithNotFound() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/restaurantss").session(session))
                .andExpect(status().isNotFound());
    }

    /**
     * The home page is a GET screen: a POST on it, with a CSRF token, is answered 405 to the
     * administrator, the only role the home page is open to.
     */
    @Test
    void answersAPostOnTheHomePageWithMethodNotAllowed() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(post("/").with(csrf()).session(session))
                .andExpect(status().isMethodNotAllowed());
    }

    /**
     * The screen of the assignments of a collaborator is open to the collaborators, and it
     * exists: a collaborator who logs in lands on it.
     */
    @Test
    void letsACollaboratorReachTheScreenOfTheirOwnAssignments() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/my-assignments").session(session))
                .andExpect(status().isOk());
    }

    /**
     * The screen of the assignments of a collaborator stays behind the authentication.
     */
    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromTheAssignmentsOfACollaborator() throws Exception {
        mockMvc.perform(get("/my-assignments"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    /**
     * The screen of the assignments of the whole network belongs to the managers, and the
     * administrators are managers: they reach it.
     */
    @Test
    void letsAnAdministratorReachTheAssignmentsOfTheNetwork() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/affectations").session(session))
                .andExpect(status().isOk());
    }

    /**
     * A collaborator does not reach the assignments of the network: they are the transversal
     * view of the administration.
     */
    @Test
    void forbidsACollaboratorToReachTheAssignmentsOfTheNetwork() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/affectations").session(session))
                .andExpect(status().isForbidden());
    }

    /**
     * The assignments of the network stay behind the authentication.
     */
    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromTheAssignmentsOfTheNetwork() throws Exception {
        mockMvc.perform(get("/affectations"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    /**
     * The logout button of the banner closes the session.
     */
    @Test
    void logsTheUserOut() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(post("/logout").with(csrf()).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    /**
     * The browser asks for the icon of the site on every page, the login screen included, and
     * the banner displays the logo on every page too: they have to be served to an anonymous
     * visitor, otherwise the request would be answered with a redirection to the login page and
     * the tab would show the default icon.
     */
    @Test
    void letsTheImagesOfTheSiteBeReachedWithoutAuthenticating() throws Exception {
        for (String path : new String[] { "/favicon.ico", "/favicon.svg", "/logo.svg" }) {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk());
        }
    }

    /**
     * The H2 console has its own chain in development: it is not sent to the login page.
     */
    @Test
    void doesNotProtectTheH2ConsoleWithTheLoginPage() throws Exception {
        mockMvc.perform(get("/h2-console"))
                .andExpect(result -> assertThat(result.getResponse().getRedirectedUrl()).isNull());
    }

    /**
     * The health check is the probe of the container and of the reverse proxy: it has to answer
     * without any credential, otherwise the probe would follow the redirection to the login
     * page and would declare a broken application healthy.
     */
    @Test
    void letsTheHealthEndpointBeReachedWithoutAuthenticating() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    /**
     * The information endpoint describes the running application: it is reserved to the
     * administrators, and an anonymous visitor is sent to the login page.
     */
    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromTheInfoEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    /**
     * A collaborator does not reach the information endpoint either.
     */
    @Test
    void forbidsACollaboratorToReachTheInfoEndpoint() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/actuator/info").session(session))
                .andExpect(status().isForbidden());
    }

    /**
     * An administrator reaches the information endpoint.
     */
    @Test
    void letsAnAdministratorReachTheInfoEndpoint() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/actuator/info").session(session))
                .andExpect(status().isOk());
    }

    /**
     * The discovery page lists the exposed endpoints: it stays behind the authentication.
     */
    @Test
    void keepsTheActuatorDiscoveryPageClosed() throws Exception {
        mockMvc.perform(get("/actuator"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    /**
     * The loggers endpoint changes the level of the loggers at runtime: it is reserved to the
     * administrators, like the information endpoint.
     */
    @Test
    void letsAnAdministratorReachTheLoggersEndpoint() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/actuator/loggers").session(session))
                .andExpect(status().isOk());
    }

    /**
     * A collaborator does not reach the loggers endpoint: changing the levels of the loggers is
     * an administration task, and the access of the endpoint is unrestricted by default.
     */
    @Test
    void forbidsACollaboratorToReachTheLoggersEndpoint() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/actuator/loggers").session(session))
                .andExpect(status().isForbidden());
    }

    /**
     * The loggers endpoint stays behind the authentication.
     */
    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromTheLoggersEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/loggers"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    /**
     * The caches endpoint shows what the application holds in memory: it is reserved to the
     * administrators, like the loggers endpoint.
     */
    @Test
    void letsAnAdministratorReachTheCachesEndpoint() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/actuator/caches").session(session))
                .andExpect(status().isOk());
    }

    /**
     * A collaborator does not reach the caches endpoint: what the application holds in memory is
     * an administration matter.
     */
    @Test
    void forbidsACollaboratorToReachTheCachesEndpoint() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/actuator/caches").session(session))
                .andExpect(status().isForbidden());
    }

    /**
     * The caches endpoint stays behind the authentication.
     */
    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromTheCachesEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/caches"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    /**
     * Authenticates a collaborator and returns the session holding the authentication.
     *
     * @param email    the email of the collaborator
     * @param password the password of the collaborator
     * @return the session holding the authentication
     * @throws Exception when the login request fails
     */
    private MockHttpSession loginAs(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/login").with(csrf())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        return (MockHttpSession) result.getRequest().getSession();
    }
}
