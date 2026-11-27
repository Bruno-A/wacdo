package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

/**
 * The login screen.
 *
 * <p>The real security configuration is imported: it is the one that opens the login screen to
 * the visitors who are not connected yet. Without it, Spring Security would answer with its own
 * generated page instead of the one of the application.
 */
@WebMvcTest(LoginController.class)
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
@Import({ SecurityConfiguration.class, RoleBasedAuthenticationSuccessHandler.class })
class LoginControllerTests {

    @Autowired
    private MockMvc mockMvc;

    /**
     * The collaborators are read from the database to authenticate them. The test does not
     * log anybody in, but the real service replaces the in-memory user Spring Boot would
     * create otherwise.
     */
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

    /**
     * The first field of the form takes the focus, so that the user can type without clicking
     * the field first. The other field does not.
     */
    @Test
    void focusesTheEmailField() throws Exception {
        String html = mockMvc.perform(get("/login"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "email");
        FormAssertions.assertFieldIsNotFocused(html, "password");
    }

    /**
     * The inputs must not be nested inside another element: an input wrapped in a div loses
     * its "textbox" role in the accessibility tree, and screen readers stop announcing it as a
     * field. The label and the input must therefore be siblings.
     */
    @Test
    void keepsTheInputsOutOfAnyWrapperElement() throws Exception {
        String html = mockMvc.perform(get("/login"))
                .andReturn().getResponse().getContentAsString();

        assertInputIsNotWrapped(html, "email");
        assertInputIsNotWrapped(html, "password");
    }

    /**
     * The acceptance criteria ask for a clear message when the credentials are wrong.
     */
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

    /**
     * The login screen offers the brand and the form, but no menu: a user who is not connected
     * yet has no section to navigate to.
     */
    @Test
    void showsNoMenuOnTheLoginPage() throws Exception {
        String html = mockMvc.perform(get("/login"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).doesNotContain(">Restaurants<");
        assertThat(html).doesNotContain(">Collaborateurs<");
        assertThat(html).doesNotContain(">Fonctions<");
    }

    /**
     * The browser reads the icon of the site in the head of the page: without the links, it
     * asks for {@code /favicon.ico} on its own, and the declaration makes it prefer the
     * scalable one.
     */
    @Test
    void declaresTheIconOfTheSite() throws Exception {
        String html = mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("rel=\"icon\"");
        assertThat(html).contains("/favicon.svg");
        assertThat(html).contains("/favicon.ico");
    }

    /**
     * Asserts that the label and the input of the field are siblings: nothing may open an
     * element between them.
     *
     * @param html the rendered page
     * @param name the identifier of the field
     */
    private static void assertInputIsNotWrapped(String html, String name) {
        Matcher labelTag = Pattern.compile("<label[^>]*for=\"" + name + "\"[^>]*>.*?</label>", Pattern.DOTALL)
                .matcher(html);
        Matcher inputTag = Pattern.compile("<input[^>]*id=\"" + name + "\"[^>]*>").matcher(html);

        assertThat(labelTag.find()).isTrue();
        assertThat(inputTag.find()).isTrue();

        String between = html.substring(labelTag.end(), inputTag.start());
        assertThat(between).doesNotContain("<");
    }
}
