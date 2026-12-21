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

    @MockitoBean
    private JobPositionService jobPositionService;

    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    private static CollaboratorPrincipal manager() {
        return new CollaboratorPrincipal(3L, "manager@wacdo.fr", Role.MANAGER, "hash");
    }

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

    @Test
    void showsTheEndDateLabelWithATypographicApostrophe() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Jusqu’au").doesNotContain("Au plus tard le");
    }

    @Test
    void showsTheStateOfEveryAssignment() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("En cours").contains("À venir").contains("Terminée");
    }

    @Test
    void rendersAReadOnlyScreen() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).doesNotContain("Modifier").doesNotContain("Supprimer");
    }

    @Test
    void opensTheSheetOfTheCollaboratorAndTheRestaurant() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("href=\"/employees/2\"").contains("href=\"/restaurants/2\"");
    }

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

    @Test
    void offersTheCollaboratorCriterionFirst() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").param("employeeName", "laitue"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Collaborateur").contains("Réinitialiser le filtre Collaborateur");
    }

    @Test
    void ignoresADateThatCannotBeRead() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        mockMvc.perform(get("/affectations").param("startDate", "31/12/2025"))
                .andExpect(status().isOk());

        verify(assignmentService).findNetworkAssignments(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(),
                eq(0));
    }

    @Test
    void dropsOneCriterionAndKeepsTheOthers() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").param("city", "nantes").param("restaurant", "graslin"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("/affectations?city=nantes").contains("/affectations?restaurant=graslin");
    }

    @Test
    void dropsTheCollaboratorCriterionAndKeepsTheOthers() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").param("employeeName", "laitue").param("city", "nantes"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("/affectations?city=nantes");
    }

    @Test
    void offersTheGlobalResetOfThePanel() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").param("city", "nantes"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Réinitialiser");
    }

    @Test
    void keepsTheInputOutOfAnyWrapperElement() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations").param("city", "nantes"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsNotWrapped(html, "city");
    }

    @Test
    void focusesTheFirstFieldOfThePanel() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "employeeName");
        FormAssertions.assertFieldIsNotFocused(html, "jobPosition");
        FormAssertions.assertFieldIsNotFocused(html, "city");
    }

    @Test
    void offersTheScreenInTheMenu() throws Exception {
        givenTheAssignmentsOfTheNetwork();

        String html = mockMvc.perform(get("/affectations"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("href=\"/affectations\"");
        MenuAssertions.assertMenuHighlights(html, "Affectations", "Restaurants", "Collaborateurs", "Fonctions");
    }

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

    @Test
    @WithAnonymousUser
    void refusesAnAnonymousVisitor() throws Exception {
        mockMvc.perform(get("/affectations"))
                .andExpect(status().is4xxClientError());
    }
}
