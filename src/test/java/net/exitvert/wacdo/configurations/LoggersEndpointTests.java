package net.exitvert.wacdo.configurations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * The loggers endpoint of the actuator: it reads the level of the loggers, and it changes it at
 * runtime, without a restart.
 *
 * <p>The endpoint itself belongs to Spring Boot Actuator. What the application owns is its
 * exposure and the rule of the security chain, which are covered by
 * {@link SecurityConfigurationTests}. This test covers the endpoint itself: it has to answer, and
 * the change it makes has to be applied.
 *
 * <p>The logger the test plays with does not exist: the change stays harmless for the other
 * tests of the suite.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:loggerstest;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
class LoggersEndpointTests {

    private static final String ADMIN_EMAIL = "ronald.mcroy@wacdo.fr";

    private static final String ADMIN_PASSWORD = "wacdo";

    private static final String PROBE_LOGGER = "net.exitvert.wacdo.tests.probe";

    private static final String EXISTING_LOGGER = "net.exitvert.wacdo";

    @Autowired
    private MockMvc mockMvc;

    /**
     * An administrator reads the level of a logger.
     *
     * @throws Exception when the request fails
     */
    @Test
    void readsTheLevelOfALogger() throws Exception {
        MockHttpSession session = loginAs();

        mockMvc.perform(get("/actuator/loggers/{logger}", EXISTING_LOGGER).session(session))
                .andExpect(status().isOk());
    }

    /**
     * An administrator changes the level of a logger: the new level is applied at runtime, and
     * the logger does not even have to exist yet.
     *
     * @throws Exception when the request fails
     */
    @Test
    void changesTheLevelOfALogger() throws Exception {
        MockHttpSession session = loginAs();

        mockMvc.perform(post("/actuator/loggers/{logger}", PROBE_LOGGER)
                        .with(csrf())
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configuredLevel\":\"DEBUG\"}"))
                .andExpect(status().isNoContent());

        String json = mockMvc.perform(get("/actuator/loggers/{logger}", PROBE_LOGGER).session(session))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(json).contains("\"configuredLevel\":\"DEBUG\"").contains("\"effectiveLevel\":\"DEBUG\"");
    }

    /**
     * Changing a level is a write: it needs the CSRF token, like every other write of the
     * application.
     *
     * @throws Exception when the request fails
     */
    @Test
    void refusesTheChangeOfALevelWithoutTheCsrfToken() throws Exception {
        MockHttpSession session = loginAs();

        mockMvc.perform(post("/actuator/loggers/{logger}", PROBE_LOGGER)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configuredLevel\":\"DEBUG\"}"))
                .andExpect(status().isForbidden());
    }

    /**
     * Authenticates an administrator and returns the session holding the authentication.
     *
     * @return the session holding the authentication
     * @throws Exception when the login request fails
     */
    private MockHttpSession loginAs() throws Exception {
        MvcResult result = mockMvc.perform(post("/login").with(csrf())
                        .param("email", ADMIN_EMAIL)
                        .param("password", ADMIN_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        return (MockHttpSession) result.getRequest().getSession();
    }
}
