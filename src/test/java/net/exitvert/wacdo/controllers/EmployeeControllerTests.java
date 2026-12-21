package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.util.HtmlUtils;

import net.exitvert.wacdo.models.AssignmentState;
import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.CollaboratorAssignmentSummary;
import net.exitvert.wacdo.services.CollaboratorAssignments;
import net.exitvert.wacdo.services.DuplicateEmployeeEmailException;
import net.exitvert.wacdo.services.EmployeeDetail;
import net.exitvert.wacdo.services.EmployeeNotFoundException;
import net.exitvert.wacdo.services.EmployeeService;
import net.exitvert.wacdo.services.EmployeeSummary;
import net.exitvert.wacdo.services.EmployeeUserDetailsService;
import net.exitvert.wacdo.services.HireDateAfterFirstAssignmentException;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.MissingAdminPasswordException;

@WebMvcTest(EmployeeController.class)
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class EmployeeControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeService employeeService;

    @MockitoBean
    private AssignmentService assignmentService;

    @MockitoBean
    private JobPositionService jobPositionService;

    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    private void givenCollaborators(String... names) {
        List<EmployeeSummary> collaborators = List.of(names).stream()
                .map(name -> new EmployeeSummary(1L, name, "Marie", "marie@wacdo.fr",
                        java.time.LocalDate.of(2021, 3, 15), false))
                .toList();
        when(employeeService.search(any(), any(), any(), anyBoolean(), anyInt()))
                .thenReturn(new PageImpl<>(collaborators, PageRequest.of(0, 10), 14));
    }

    private void givenACollaboratorSheet() {
        EmployeeDetail collaborator = new EmployeeDetail(2L, "LAITUE", "Alice", "alice.laitue@wacdo.fr",
                LocalDate.of(2019, 5, 13), false, LocalDateTime.of(2021, 1, 4, 9, 30),
                LocalDateTime.of(2026, 2, 1, 10, 0));

        CollaboratorAssignmentSummary planned = new CollaboratorAssignmentSummary(11L, "WacDO Nantes - Graslin",
                "Nantes", "Équipier polyvalent", LocalDate.of(2026, 1, 15), null, AssignmentState.PLANNED);

        CollaboratorAssignmentSummary current = new CollaboratorAssignmentSummary(10L, "WacDO Bordeaux - Lac",
                "Bordeaux", "Équipier polyvalent", LocalDate.of(2024, 1, 1), null, AssignmentState.ONGOING);

        CollaboratorAssignmentSummary history = new CollaboratorAssignmentSummary(9L, "WacDO Paris - Bastille",
                "Paris", "Manager", LocalDate.of(2022, 6, 20), LocalDate.of(2024, 12, 31), AssignmentState.ENDED);

        when(employeeService.findById(2L)).thenReturn(collaborator);
        when(assignmentService.findCollaboratorAssignments(eq(2L), any(), any(), anyInt()))
                .thenReturn(new CollaboratorAssignments(List.of(planned), List.of(current),
                        new PageImpl<>(List.of(history), PageRequest.of(0, 10), 1)));
    }

    @Test
    void rendersTheListWithoutAnyResetLinkWhenNoCriterionIsApplied() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("DURAND Camille")))
                .andExpect(content().string(Matchers.containsString("marie@wacdo.fr")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Réinitialiser le filtre"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString(">Réinitialiser<"))));
    }

    @Test
    void highlightsTheCollaboratorsSectionInTheMenu() throws Exception {
        givenCollaborators("DURAND Camille");

        String html = mockMvc.perform(get("/employees"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuHighlights(html, "Collaborateurs", "Restaurants", "Fonctions");
    }

    @Test
    void focusesTheFirstFieldOfTheFilterPanel() throws Exception {
        givenCollaborators("DURAND Camille");

        String html = mockMvc.perform(get("/employees"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "lastName");
        FormAssertions.assertFieldIsNotFocused(html, "firstName");
        FormAssertions.assertFieldIsNotFocused(html, "email");
    }

    @Test
    void rendersTheHireDateInTheFrenchFormat() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("15/03/2021")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("2021-03-15"))));
    }

    @Test
    void offersAResetLinkOnEachAppliedCriterion() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees").param("lastName", "Durand").param("email", "marie@wacdo.fr"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Réinitialiser le filtre Nom")))
                .andExpect(content().string(Matchers.containsString("Réinitialiser le filtre Email")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Réinitialiser le filtre Prénom"))));
    }

    @Test
    void theResetLinkOfACriterionDropsOnlyThatCriterion() throws Exception {
        givenCollaborators("DURAND Camille");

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
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees").param("lastName", "Durand"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/employees\"")))
                .andExpect(content().string(Matchers.containsString("Réinitialiser")));
    }

    @Test
    void doesNotFailOnANegativePageNumber() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees").param("page", "-1"))
                .andExpect(status().isOk());
    }

    @Test
    void keepsTheInputOutOfAnyWrapperElement() throws Exception {
        givenCollaborators("DURAND Camille");

        String html = mockMvc.perform(get("/employees").param("lastName", "Durand"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsNotWrapped(html, "lastName");
    }

    @Test
    void offersACreationButtonOnTheListing() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nouveau collaborateur")))
                .andExpect(content().string(Matchers.containsString("href=\"/employees/new\"")));
    }

    @Test
    void offersAButtonForTheCollaboratorsWhoAreAvailable() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Collaborateurs disponibles")))
                .andExpect(content().string(Matchers.containsString("href=\"/employees?available=true\"")));
    }

    @Test
    void asksTheServiceForTheCollaboratorsWhoAreAvailable() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees").param("available", "true"))
                .andExpect(status().isOk());

        verify(employeeService).search(null, null, null, true, 0);
    }

    @Test
    void showsTheAvailableBadgeWhenTheListingIsFiltered() throws Exception {
        givenCollaborators("DURAND Camille");

        String html = mockMvc.perform(get("/employees").param("available", "true"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Disponible");
        assertThat(html).doesNotContain("🟢 Actif");
    }

    @Test
    void rendersTheCreationForm() throws Exception {
        mockMvc.perform(get("/employees/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nouveau collaborateur")))
                .andExpect(content().string(Matchers.containsString("action=\"/employees\"")))
                .andExpect(content().string(Matchers.containsString("Enregistrer")))
                .andExpect(content().string(Matchers.containsString("Annuler")));
    }

    @Test
    void focusesTheFirstFieldOfTheCreationForm() throws Exception {
        String html = mockMvc.perform(get("/employees/new"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "lastName");
        FormAssertions.assertFieldIsNotFocused(html, "firstName");
        FormAssertions.assertFieldIsNotFocused(html, "email");
        FormAssertions.assertFieldIsNotFocused(html, "hireDate");
    }

    @Test
    void keepsTheInputOfTheCreationFormOutOfAnyWrapperElement() throws Exception {
        String html = mockMvc.perform(get("/employees/new"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsNotWrapped(html, "lastName");
        FormAssertions.assertFieldIsNotWrapped(html, "firstName");
        FormAssertions.assertFieldIsNotWrapped(html, "email");
        FormAssertions.assertFieldIsNotWrapped(html, "hireDate");
    }

    @Test
    void createsACollaborator() throws Exception {
        when(employeeService.create(anyString(), anyString(), anyString(), any(), anyBoolean(), any()))
                .thenReturn(new EmployeeSummary(15L, "Martin", "Camille", "camille.martin@wacdo.fr",
                        LocalDate.of(2026, 11, 23), false));

        mockMvc.perform(post("/employees").with(csrf())
                        .param("lastName", "Martin")
                        .param("firstName", "Camille")
                        .param("email", "camille.martin@wacdo.fr")
                        .param("hireDate", "2026-11-23")
                        .param("password", "collaborateur"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees"));

        verify(employeeService).create("Martin", "Camille", "camille.martin@wacdo.fr",
                LocalDate.of(2026, 11, 23), false, "collaborateur");
    }

    @Test
    void createsAnAdministrator() throws Exception {
        when(employeeService.create(anyString(), anyString(), anyString(), any(), anyBoolean(), any()))
                .thenReturn(new EmployeeSummary(15L, "Martin", "Camille", "camille.martin@wacdo.fr",
                        LocalDate.of(2026, 11, 23), true));

        mockMvc.perform(post("/employees").with(csrf())
                        .param("lastName", "Martin")
                        .param("firstName", "Camille")
                        .param("email", "camille.martin@wacdo.fr")
                        .param("hireDate", "2026-11-23")
                        .param("password", "collaborateur")
                        .param("admin", "true"))
                .andExpect(status().is3xxRedirection());

        verify(employeeService).create("Martin", "Camille", "camille.martin@wacdo.fr",
                LocalDate.of(2026, 11, 23), true, "collaborateur");
    }

    @Test
    void refusesToCreateACollaboratorWithoutAMandatoryField() throws Exception {
        String html = render(post("/employees").with(csrf())
                .param("lastName", "  ")
                .param("firstName", "Camille")
                .param("email", "camille.martin@wacdo.fr")
                .param("hireDate", "2026-11-23"));

        assertThat(html).contains("Le nom du collaborateur est obligatoire.");

        verify(employeeService, never()).create(any(), any(), any(), any(), anyBoolean(), any());
    }

    @Test
    void refusesToCreateACollaboratorWhoseEmailIsAlreadyTaken() throws Exception {
        when(employeeService.create(anyString(), anyString(), anyString(), any(), anyBoolean(), any()))
                .thenThrow(new DuplicateEmployeeEmailException("camille.martin@wacdo.fr"));

        String html = render(post("/employees").with(csrf())
                .param("lastName", "Martin")
                .param("firstName", "Camille")
                .param("email", "camille.martin@wacdo.fr")
                .param("hireDate", "2026-11-23"));

        assertThat(html).contains("Un collaborateur porte déjà l’email");
    }

    @Test
    void refusesToCreateAnAdministratorWithoutAPassword() throws Exception {
        when(employeeService.create(anyString(), anyString(), anyString(), any(), anyBoolean(), any()))
                .thenThrow(new MissingAdminPasswordException());

        String html = render(post("/employees").with(csrf())
                .param("lastName", "Martin")
                .param("firstName", "Camille")
                .param("email", "camille.martin@wacdo.fr")
                .param("hireDate", "2026-11-23")
                .param("admin", "true"));

        assertThat(html).contains("Un administrateur doit avoir un mot de passe");

        verify(employeeService).create("Martin", "Camille", "camille.martin@wacdo.fr",
                LocalDate.of(2026, 11, 23), true, null);
    }

    @Test
    void confirmsTheCreationOnTheListing() throws Exception {
        givenCollaborators("DURAND Camille");

        String html = render(get("/employees")
                .flashAttr("successMessage", "Le collaborateur « DURAND Camille » a été créé."));

        assertThat(html).contains("Le collaborateur « DURAND Camille » a été créé.");
    }

    @Test
    void rendersTheSheetOfTheCollaborator() throws Exception {
        givenACollaboratorSheet();

        mockMvc.perform(get("/employees/2"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees/detail"))
                .andExpect(content().string(Matchers.containsString("LAITUE Alice")))
                .andExpect(content().string(Matchers.containsString("alice.laitue@wacdo.fr")))
                .andExpect(content().string(Matchers.containsString("13/05/2019")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("2019-05-13"))));
    }

    @Test
    void separatesTheCurrentAssignmentsFromTheHistory() throws Exception {
        givenACollaboratorSheet();

        String html = render(get("/employees/2"));

        assertThat(html).contains("Affectations à venir");
        assertThat(html).contains("Affectations en cours");
        assertThat(html).contains("Historique");
        assertThat(html).contains("WacDO Nantes - Graslin");
        assertThat(html).contains("WacDO Bordeaux - Lac");
        assertThat(html).contains("WacDO Paris - Bastille");
    }

    @Test
    void offersTheEditionOfTheAssignmentsThatAreNotOver() throws Exception {
        givenACollaboratorSheet();

        String html = render(get("/employees/2"));

        assertThat(html).contains("href=\"/employees/2/assignments/11/edit\"");
        assertThat(html).contains("href=\"/employees/2/assignments/10/edit\"");
        assertThat(html).doesNotContain("href=\"/employees/2/assignments/9/edit\"");
    }

    @Test
    void asksTheServiceForTheAssignmentsWithTheCriteria() throws Exception {
        givenACollaboratorSheet();

        mockMvc.perform(get("/employees/2").param("jobPosition", "Équipier polyvalent")
                        .param("startDate", "2024-01-01"))
                .andExpect(status().isOk());

        verify(assignmentService).findCollaboratorAssignments(2L, "Équipier polyvalent",
                LocalDate.of(2024, 1, 1), 0);
    }

    @Test
    void ignoresACriterionThatIsNotADate() throws Exception {
        givenACollaboratorSheet();

        mockMvc.perform(get("/employees/2").param("startDate", "hier"))
                .andExpect(status().isOk());

        verify(assignmentService).findCollaboratorAssignments(2L, null, null, 0);
    }

    @Test
    void answersNotFoundWhenTheCollaboratorDoesNotExist() throws Exception {
        when(employeeService.findById(99L)).thenThrow(new EmployeeNotFoundException(99L));

        mockMvc.perform(get("/employees/99"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void focusesTheFirstFieldOfTheFilterPanelOfTheSheet() throws Exception {
        givenACollaboratorSheet();

        String html = render(get("/employees/2"));

        FormAssertions.assertFieldIsFocused(html, "jobPosition");
        FormAssertions.assertFieldIsNotFocused(html, "startDate");
    }

    @Test
    void highlightsTheCollaboratorsSectionInTheMenuOfTheSheet() throws Exception {
        givenACollaboratorSheet();

        String html = render(get("/employees/2"));

        MenuAssertions.assertMenuHighlights(html, "Collaborateurs", "Restaurants", "Fonctions");
    }

    @Test
    void linksEveryCollaboratorToHisSheet() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/employees/1\"")));
    }

    @Test
    void offersTheSameAffordanceAsTheListingOfTheRestaurants() throws Exception {
        givenCollaborators("DURAND Camille");

        String html = render(get("/employees"));

        assertThat(html).contains("Voir la fiche →");
        assertThat(html).contains("hover:bg-wacdo-yellowLight");
        assertThat(html).contains("focus-visible:ring-4");
    }

    @Test
    void rendersTheEditionFormWithTheValuesOfTheCollaborator() throws Exception {
        givenACollaboratorSheet();

        mockMvc.perform(get("/employees/2/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("employees/form"))
                .andExpect(content().string(Matchers.containsString("Modifier le collaborateur")))
                .andExpect(content().string(Matchers.containsString("LAITUE")))
                .andExpect(content().string(Matchers.containsString("alice.laitue@wacdo.fr")))
                .andExpect(content().string(Matchers.containsString("2019-05-13")))
                .andExpect(content().string(Matchers.containsString("action=\"/employees/2\"")))
                .andExpect(content().string(Matchers.containsString("href=\"/employees/2\"")));
    }

    @Test
    void keepsThePasswordOutOfTheEditionForm() throws Exception {
        givenACollaboratorSheet();

        String html = render(get("/employees/2/edit"));

        assertThat(html).contains("Laissez le champ vide pour conserver le mot de passe actuel.");
        assertThat(html).doesNotContain("$2a$");
    }

    @Test
    void editsACollaborator() throws Exception {
        when(employeeService.update(eq(2L), anyString(), anyString(), anyString(), any(), anyBoolean(), any()))
                .thenReturn(new EmployeeSummary(2L, "LAITUE", "Alice", "alice.laitue@wacdo.fr",
                        LocalDate.of(2019, 5, 13), false));

        mockMvc.perform(post("/employees/2").with(csrf())
                        .param("lastName", "LAITUE")
                        .param("firstName", "Alice")
                        .param("email", "alice.laitue@wacdo.fr")
                        .param("hireDate", "2019-05-13"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees/2"));

        verify(employeeService).update(2L, "LAITUE", "Alice", "alice.laitue@wacdo.fr",
                LocalDate.of(2019, 5, 13), false, null);
    }

    @Test
    void refusesAnEditionWithAMissingField() throws Exception {
        String html = render(post("/employees/2").with(csrf())
                        .param("lastName", "LAITUE")
                        .param("firstName", "Alice")
                        .param("hireDate", "2019-05-13"));

        assertThat(html).contains("L’email du collaborateur est obligatoire");
    }

    @Test
    void refusesToEditACollaboratorWhoseEmailIsAlreadyTaken() throws Exception {
        when(employeeService.update(any(), any(), any(), any(), any(), anyBoolean(), any()))
                .thenThrow(new DuplicateEmployeeEmailException("ronald.mcroy@wacdo.fr"));

        String html = render(post("/employees/2").with(csrf())
                        .param("lastName", "LAITUE")
                        .param("firstName", "Alice")
                        .param("email", "ronald.mcroy@wacdo.fr")
                        .param("hireDate", "2019-05-13"));

        assertThat(html).contains("porte déjà l’email");
    }

    @Test
    void refusesToGiveTheRightsWithoutAPassword() throws Exception {
        when(employeeService.update(any(), any(), any(), any(), any(), anyBoolean(), any()))
                .thenThrow(new MissingAdminPasswordException());

        String html = render(post("/employees/2").with(csrf())
                        .param("lastName", "LAITUE")
                        .param("firstName", "Alice")
                        .param("email", "alice.laitue@wacdo.fr")
                        .param("hireDate", "2019-05-13")
                        .param("admin", "true"));

        assertThat(html).contains("Un administrateur doit avoir un mot de passe");
    }

    @Test
    void refusesAHireDateAfterTheFirstAssignment() throws Exception {
        when(employeeService.update(any(), any(), any(), any(), any(), anyBoolean(), any()))
                .thenThrow(new HireDateAfterFirstAssignmentException(LocalDate.of(2019, 5, 14), "LAITUE Alice",
                        LocalDate.of(2019, 5, 13)));

        String html = render(post("/employees/2").with(csrf())
                        .param("lastName", "LAITUE")
                        .param("firstName", "Alice")
                        .param("email", "alice.laitue@wacdo.fr")
                        .param("hireDate", "2019-05-14"));

        assertThat(html).contains("ne peut pas être postérieure au début de sa première affectation");
    }

    @Test
    void answersNotFoundWhenTheCollaboratorToEditDoesNotExist() throws Exception {
        when(employeeService.findById(99L)).thenThrow(new EmployeeNotFoundException(99L));

        mockMvc.perform(get("/employees/99/edit"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    private String render(MockHttpServletRequestBuilder request) throws Exception {
        return HtmlUtils.htmlUnescape(mockMvc.perform(request)
                .andReturn().getResponse().getContentAsString());
    }
}
