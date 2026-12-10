package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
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
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import net.exitvert.wacdo.configurations.CollaboratorPrincipal;
import net.exitvert.wacdo.models.AssignmentState;
import net.exitvert.wacdo.models.Role;
import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.EmployeeUserDetailsService;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.NetworkAssignmentSummary;

@WebMvcTest(AssignmentSearchController.class)
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class AssignmentSearchControllerTests {

    private static final Long ALICE_ID = 2L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssignmentService assignmentService;

    /**
     * The functions are read from the database to fill the list of choices of the panel.
     */
    @MockitoBean
    private JobPositionService jobPositionService;

    /**
     * The collaborators are read from the database to authenticate them. The test does not log
     * anybody in, but the real service replaces the in-memory user Spring Boot would create
     * otherwise.
     */
    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    /**
     * The manager connected to the application.
     *
     * @return the connected manager
     */
    private static CollaboratorPrincipal manager() {
        return new CollaboratorPrincipal(3L, "manager@wacdo.fr", Role.MANAGER, "hash");
    }

    /**
     * The three states of an assignment: the one that is running, the one that is coming and
     * the one that is over.
     */
    private void givenTheAssignmentsOfTheNetwork() {
        NetworkAssignmentSummary current = new NetworkAssignmentSummary(1L, ALICE_ID, "LAITUE", "Alice",
                "Équipier polyvalent", 2L, "WacDO Bordeaux - Lac", "Bordeaux", LocalDate.of(2025, 2, 1), null,
                AssignmentState.ONGOING);
        NetworkAssignmentSummary planned = new NetworkAssignmentSummary(2L, ALICE_ID, "LAITUE", "Alice",
                "Équipier polyvalent", 12L, "WacDO Nantes - Graslin", "Nantes", LocalDate.of(2027, 1, 27), null,
                AssignmentState.PLANNED);
        NetworkAssignmentSummary ended = new NetworkAssignmentSummary(3L, ALICE_ID, "LAITUE", "Alice",
                "Équipier polyvalent", 1L, "WacDO Paris - Bastille", "Paris", LocalDate.of(2022, 6, 20),
                LocalDate.of(2024, 12, 31), AssignmentState.ENDED);

        when(assignmentService.findNetworkAssignments(any(), any(), any(), any(), any(), any(), anyInt()))
                .thenReturn(new PageImpl<>(List.of(current, planned, ended), PageRequest.of(0, 10), 24));
    }

    /**
     * The screen shows the assignments of the network: the collaborator, the job position, the
     * restaurant and the period of each of them.
     */
    @Test
    void rendersTheAssignmentsOfTheNetwork() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        mockMvc.perform(get("/affectations"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Recherche des affectations")))
                .andExpect(content().string(Matchers.containsString("WacDO Bordeaux - Lac")))
                .andExpect(content().string(Matchers.containsString("WacDO Nantes - Graslin")))
                .andExpect(content().string(Matchers.containsString("Bordeaux")))
                .andExpect(content().string(Matchers.containsString("Équipier polyvalent")))
                // the dates are shown in the French format
                .andExpect(content().string(Matchers.containsString("01/02/2025")))
                .andExpect(content().string(Matchers.containsString("31/12/2024")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("2025-02-01"))));
    }

    /**
     * The label of the end date holds an apostrophe: the typographic one.
     *
     * <p>The parameters of a fragment are tokenized by AttoParser, which only accepts literals
     * between single quotes: an ASCII apostrophe would close the literal and break the whole
     * page.
     */
    @Test
    void showsTheEndDateLabelWithATypographicApostrophe() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Jusqu’au").doesNotContain("Au plus tard le");
    }

    /**
     * The three states of an assignment are shown: the collaborator works there now, he comes
     * later, or that period is over.
     */
    @Test
    void showsTheStateOfEveryAssignment() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("En cours").contains("À venir").contains("Terminée");
    }

    /**
     * The screen is read-only: it offers no button to change an assignment.
     */
    @Test
    void rendersAReadOnlyScreen() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).doesNotContain("Modifier").doesNotContain("Supprimer");
    }

    /**
     * A row opens the sheet of the collaborator and the sheet of the restaurant.
     */
    @Test
    void opensTheSheetOfTheCollaboratorAndTheRestaurant() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("href=\"/employees/2\"").contains("href=\"/restaurants/2\"");
    }

    /**
     * The criteria of the request reach the service, which decides what they mean.
     */
    @Test
    void asksTheServiceForTheAssignmentsOfTheNetwork() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        mockMvc.perform(get("/affectations")
                .param("employeeName", "laitue")
                .param("jobPosition", "Équipier polyvalent")
                .param("city", "nantes")
                .param("restaurant", "graslin")
                .param("startDate", "2025-01-01")
                .param("endDate", "2026-12-31"))
                .andExpect(status().isOk());

        verify(assignmentService).findNetworkAssignments(eq("laitue"), eq("Équipier polyvalent"),
                eq(LocalDate.of(2025, 1, 1)), eq(LocalDate.of(2026, 12, 31)), eq("nantes"), eq("graslin"), eq(0));
    }

    /**
     * The criterion of the collaborator is the first one of the panel: it is the only screen
     * that reads the assignments of a person across the whole chain.
     */
    @Test
    void offersTheCollaboratorCriterionFirst() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").param("employeeName", "laitue"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Collaborateur").contains("Réinitialiser le filtre Collaborateur");
    }

    /**
     * A date that cannot be read is ignored, rather than refused: the criterion comes from a
     * form, and a mistyped date must not break the page.
     */
    @Test
    void ignoresADateThatCannotBeRead() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        mockMvc.perform(get("/affectations").param("startDate", "31/12/2025"))
                .andExpect(status().isOk());

        verify(assignmentService).findNetworkAssignments(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(),
                eq(0));
    }

    /**
     * The reset link drops one criterion and keeps the other ones.
     */
    @Test
    void dropsOneCriterionAndKeepsTheOthers() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").param("city", "nantes").param("restaurant", "graslin"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("/affectations?city=nantes").contains("/affectations?restaurant=graslin");
    }

    /**
     * The reset link of the collaborator drops it and keeps the other criteria.
     */
    @Test
    void dropsTheCollaboratorCriterionAndKeepsTheOthers() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").param("employeeName", "laitue").param("city", "nantes"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("/affectations?city=nantes");
    }

    /**
     * The panel offers a global reset when a criterion filters the listing.
     */
    @Test
    void offersTheGlobalResetOfThePanel() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").param("city", "nantes"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Réinitialiser");
    }

    /**
     * An input wrapped in a div loses its "textbox" role in the accessibility tree: the label,
     * the input and the reset link have to be siblings.
     */
    @Test
    void keepsTheInputOutOfAnyWrapperElement() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").param("city", "nantes"))
                .andReturn().getResponse().getContentAsString();

        Matcher labelTag = Pattern.compile("<label[^>]*for=\"city\"[^>]*>.*?</label>", Pattern.DOTALL).matcher(html);
        Matcher inputTag = Pattern.compile("<input[^>]*id=\"city\"[^>]*>").matcher(html);

        assertThat(labelTag.find()).isTrue();
        assertThat(inputTag.find()).isTrue();

        // Nothing may open an element between the label and the input.
        String between = html.substring(labelTag.end(), inputTag.start());
        assertThat(between).doesNotContain("<");
    }

    /**
     * The first field of the panel takes the focus, so that the user can type without clicking
     * the field first.
     */
    @Test
    void focusesTheFirstFieldOfThePanel() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "employeeName");
        FormAssertions.assertFieldIsNotFocused(html, "jobPosition");
        FormAssertions.assertFieldIsNotFocused(html, "city");
    }

    /**
     * The screen is in the menu of the administrator, and the menu highlights it.
     */
    @Test
    void offersTheScreenInTheMenu() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("href=\"/affectations\"");
        MenuAssertions.assertMenuHighlights(html, "Affectations", "Restaurants", "Collaborateurs", "Fonctions");
    }

    /**
     * The manager reaches the assignments of the network, and no section of the administration.
     */
    @Test
    void offersTheScreenToAManager() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").with(user(manager())))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("href=\"/affectations\"");
        MenuAssertions.assertMenuDoesNotOffer(html, "Restaurants");
        MenuAssertions.assertMenuDoesNotOffer(html, "Collaborateurs");
        MenuAssertions.assertMenuDoesNotOffer(html, "Fonctions");
    }

    /**
     * The screen stays behind the authentication.
     *
     * <p>The slice of the test does not load the chain of the application, which answers a
     * redirection to the login page; the real chain is covered by
     * {@code SecurityConfigurationTests}.
     */
    @Test
    @WithAnonymousUser
    void refusesAnAnonymousVisitor() throws Exception {
        mockMvc.perform(get("/affectations"))
                .andExpect(status().is4xxClientError());
    }
}
