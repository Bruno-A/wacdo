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

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:securitytest;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
class SecurityConfigurationTests {

    private static final String ADMIN_EMAIL = "ronald.mcroy@wacdo.fr";
    private static final String ADMIN_PASSWORD = "wacdo";
    private static final String COLLABORATOR_EMAIL = "alice.laitue@wacdo.fr";
    private static final String COLLABORATOR_PASSWORD = "collaborateur";

    @Autowired
    private MockMvc mockMvc;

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

    @Test
    void sendsAnAdministratorToTheAdministrationSpace() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("email", ADMIN_EMAIL)
                        .param("password", ADMIN_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void sendsACollaboratorToTheirOwnAssignments() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("email", COLLABORATOR_EMAIL)
                        .param("password", COLLABORATOR_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-assignments"));
    }

    @Test
    void refusesACollaboratorWithoutPassword() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("email", "pierre.patate@wacdo.fr")
                        .param("password", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void refusesARequestWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/login")
                        .param("email", ADMIN_EMAIL)
                        .param("password", ADMIN_PASSWORD))
                .andExpect(status().isForbidden());
    }

    @Test
    void sendsAnAnonymousVisitorToTheLoginPage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromEveryScreen() throws Exception {
        for (String path : new String[] { "/", "/restaurants", "/employees", "/job-positions" }) {
            mockMvc.perform(get(path))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));
        }
    }

    @Test
    void letsTheLoginPageBeReachedWithoutAuthenticating() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void letsAnAdministratorReachTheAdministrationScreens() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/restaurants").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void forbidsACollaboratorToReachTheAdministrationScreens() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/restaurants").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void answersAnUnknownPageWithNotFound() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/restaurantss").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    void answersAPostOnTheHomePageWithMethodNotAllowed() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(post("/").with(csrf()).session(session))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void letsACollaboratorReachTheScreenOfTheirOwnAssignments() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/my-assignments").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromTheAssignmentsOfACollaborator() throws Exception {
        mockMvc.perform(get("/my-assignments"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void letsAnAdministratorReachTheAssignmentsOfTheNetwork() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/affectations").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void forbidsACollaboratorToReachTheAssignmentsOfTheNetwork() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/affectations").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromTheAssignmentsOfTheNetwork() throws Exception {
        mockMvc.perform(get("/affectations"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void logsTheUserOut() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(post("/logout").with(csrf()).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    void letsTheImagesOfTheSiteBeReachedWithoutAuthenticating() throws Exception {
        for (String path : new String[] { "/favicon.ico", "/favicon.svg", "/logo.svg" }) {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void doesNotProtectTheH2ConsoleWithTheLoginPage() throws Exception {
        mockMvc.perform(get("/h2-console"))
                .andExpect(result -> assertThat(result.getResponse().getRedirectedUrl()).isNull());
    }

    @Test
    void letsTheHealthEndpointBeReachedWithoutAuthenticating() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromTheInfoEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void forbidsACollaboratorToReachTheInfoEndpoint() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/actuator/info").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void letsAnAdministratorReachTheInfoEndpoint() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/actuator/info").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void keepsTheActuatorDiscoveryPageClosed() throws Exception {
        mockMvc.perform(get("/actuator"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void letsAnAdministratorReachTheLoggersEndpoint() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/actuator/loggers").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void forbidsACollaboratorToReachTheLoggersEndpoint() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/actuator/loggers").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromTheLoggersEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/loggers"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void letsAnAdministratorReachTheCachesEndpoint() throws Exception {
        MockHttpSession session = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/actuator/caches").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void forbidsACollaboratorToReachTheCachesEndpoint() throws Exception {
        MockHttpSession session = loginAs(COLLABORATOR_EMAIL, COLLABORATOR_PASSWORD);

        mockMvc.perform(get("/actuator/caches").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void sendsAnAnonymousVisitorToTheLoginPageFromTheCachesEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/caches"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    private MockHttpSession loginAs(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/login").with(csrf())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        return (MockHttpSession) result.getRequest().getSession();
    }
}
