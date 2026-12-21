package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import net.exitvert.wacdo.configurations.RoleBasedAuthenticationSuccessHandler;
import net.exitvert.wacdo.configurations.SecurityConfiguration;
import net.exitvert.wacdo.services.EmployeeUserDetailsService;

@WebMvcTest(LoginController.class)
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
@Import({ SecurityConfiguration.class, RoleBasedAuthenticationSuccessHandler.class })
class LoginControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    @Test
    void rendersTheLoginPage() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Se connecter")))
                .andExpect(content().string(Matchers.containsString("action=\"/login\"")))
                .andExpect(content().string(Matchers.containsString("name=\"email\"")))
                .andExpect(content().string(Matchers.containsString("name=\"password\"")));
    }

    @Test
    void focusesTheEmailField() throws Exception {
        String html = mockMvc.perform(get("/login"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "email");
        FormAssertions.assertFieldIsNotFocused(html, "password");
    }

    @Test
    void keepsTheInputsOutOfAnyWrapperElement() throws Exception {
        String html = mockMvc.perform(get("/login"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsNotWrapped(html, "email");
        FormAssertions.assertFieldIsNotWrapped(html, "password");
    }

    @Test
    void explainsThatTheCredentialsAreWrong() throws Exception {
        String html = mockMvc.perform(get("/login").param("error", ""))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Email ou mot de passe incorrect");
    }

    @Test
    void confirmsTheLogout() throws Exception {
        String html = mockMvc.perform(get("/login").param("logout", ""))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Vous avez été déconnecté");
    }

    @Test
    void showsNoMenuOnTheLoginPage() throws Exception {
        String html = mockMvc.perform(get("/login"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).doesNotContain(">Restaurants<");
        assertThat(html).doesNotContain(">Collaborateurs<");
        assertThat(html).doesNotContain(">Fonctions<");
    }

    @Test
    void declaresTheIconOfTheSite() throws Exception {
        String html = mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("rel=\"icon\"");
        assertThat(html).contains("/favicon.svg");
        assertThat(html).contains("/favicon.ico");
    }

}
