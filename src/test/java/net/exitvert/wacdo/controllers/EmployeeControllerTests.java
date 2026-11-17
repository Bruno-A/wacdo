package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import net.exitvert.wacdo.services.EmployeeService;
import net.exitvert.wacdo.services.EmployeeSummary;
import net.exitvert.wacdo.services.EmployeeUserDetailsService;

@WebMvcTest(EmployeeController.class)
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class EmployeeControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeService employeeService;

    /**
     * The collaborators are read from the database to authenticate them. The test does not
     * log anybody in, but the real service replaces the in-memory user Spring Boot would
     * create otherwise.
     */
    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    private void givenCollaborators(String... names) {
        List<EmployeeSummary> collaborators = List.of(names).stream()
                .map(name -> new EmployeeSummary(1L, name, "Marie", "marie@wacdo.fr",
                        java.time.LocalDate.of(2021, 3, 15), false))
                .toList();
        when(employeeService.search(any(), any(), any(), anyInt()))
                .thenReturn(new PageImpl<>(collaborators, PageRequest.of(0, 10), 14));
    }

    @Test
    void rendersTheListWithoutAnyResetLinkWhenNoCriterionIsApplied() throws Exception {
        givenCollaborators("Durand Camille");

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Durand Camille")))
                .andExpect(content().string(Matchers.containsString("marie@wacdo.fr")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Réinitialiser le filtre"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString(">Réinitialiser<"))));
    }

    /**
     * The menu highlights the section of the page being displayed, so that the user always
     * knows where he is.
     */
    @Test
    void highlightsTheCollaboratorsSectionInTheMenu() throws Exception {
        givenCollaborators("Durand Camille");

        String html = mockMvc.perform(get("/employees"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuHighlights(html, "Collaborateurs", "Restaurants", "Fonctions");
    }

    /**
     * The first field of the form takes the focus, so that the user can type without clicking
     * the field first. The other fields do not.
     */
    @Test
    void focusesTheFirstFieldOfTheFilterPanel() throws Exception {
        givenCollaborators("Durand Camille");

        String html = mockMvc.perform(get("/employees"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "lastName");
        FormAssertions.assertFieldIsNotFocused(html, "firstName");
        FormAssertions.assertFieldIsNotFocused(html, "email");
    }

    /** The dates are shown to the user in the French format, day first. */
    @Test
    void rendersTheHireDateInTheFrenchFormat() throws Exception {
        givenCollaborators("Durand Camille");

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("15/03/2021")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("2021-03-15"))));
    }

    @Test
    void offersAResetLinkOnEachAppliedCriterion() throws Exception {
        givenCollaborators("Durand Camille");

        mockMvc.perform(get("/employees").param("lastName", "Durand").param("email", "marie@wacdo.fr"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Réinitialiser le filtre Nom")))
                .andExpect(content().string(Matchers.containsString("Réinitialiser le filtre Email")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Réinitialiser le filtre Prénom"))));
    }

    @Test
    void theResetLinkOfACriterionDropsOnlyThatCriterion() throws Exception {
        givenCollaborators("Durand Camille");

        mockMvc.perform(get("/employees").param("lastName", "Durand").param("firstName", "Camille")
                .param("email", "marie@wacdo.fr"))
                .andExpect(status().isOk())
                // dropping "lastName" keeps the first name and the email
                .andExpect(content().string(
                        Matchers.containsString("href=\"/employees?firstName=Camille&amp;email=marie@wacdo.fr\"")))
                // dropping "firstName" keeps the last name and the email
                .andExpect(content().string(
                        Matchers.containsString("href=\"/employees?lastName=Durand&amp;email=marie@wacdo.fr\"")))
                // dropping "email" keeps the last name and the first name
                .andExpect(content().string(
                        Matchers.containsString("href=\"/employees?lastName=Durand&amp;firstName=Camille\"")));
    }

    @Test
    void offersAGlobalResetWhenACriterionIsApplied() throws Exception {
        givenCollaborators("Durand Camille");

        mockMvc.perform(get("/employees").param("lastName", "Durand"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/employees\"")))
                .andExpect(content().string(Matchers.containsString("Réinitialiser")));
    }

    @Test
    void doesNotFailOnANegativePageNumber() throws Exception {
        givenCollaborators("Durand Camille");

        mockMvc.perform(get("/employees").param("page", "-1"))
                .andExpect(status().isOk());
    }

    /**
     * The input must not be nested inside another element: an input wrapped in a div loses its
     * "textbox" role in the accessibility tree, and screen readers stop announcing it as a field.
     * The label, the input and the reset link must therefore be siblings.
     */
    @Test
    void keepsTheInputOutOfAnyWrapperElement() throws Exception {
        givenCollaborators("Durand Camille");

        String html = mockMvc.perform(get("/employees").param("lastName", "Durand"))
                .andReturn().getResponse().getContentAsString();

        Matcher labelTag = Pattern.compile("<label[^>]*for=\"lastName\"[^>]*>.*?</label>", Pattern.DOTALL).matcher(html);
        Matcher inputTag = Pattern.compile("<input[^>]*id=\"lastName\"[^>]*>").matcher(html);

        assertThat(labelTag.find()).isTrue();
        assertThat(inputTag.find()).isTrue();

        // Nothing may open an element between the label and the input.
        String between = html.substring(labelTag.end(), inputTag.start());
        assertThat(between).doesNotContain("<");
    }
}
