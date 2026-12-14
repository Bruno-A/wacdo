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

    /**
     * The sheet of a collaborator displays his assignments, and the service holds the rules of
     * them.
     */
    @MockitoBean
    private AssignmentService assignmentService;

    /**
     * The functions are read from the database to fill the list of choices of the panel.
     */
    @MockitoBean
    private JobPositionService jobPositionService;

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
        when(employeeService.search(any(), any(), any(), anyBoolean(), anyInt()))
                .thenReturn(new PageImpl<>(collaborators, PageRequest.of(0, 10), 14));
    }

    /**
     * The sheet of a collaborator: his identity, the assignment that is coming, the one that is
     * running, and the one that is over.
     */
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

    /**
     * The menu highlights the section of the page being displayed, so that the user always
     * knows where he is.
     */
    @Test
    void highlightsTheCollaboratorsSectionInTheMenu() throws Exception {
        givenCollaborators("DURAND Camille");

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
        givenCollaborators("DURAND Camille");

        String html = mockMvc.perform(get("/employees"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "lastName");
        FormAssertions.assertFieldIsNotFocused(html, "firstName");
        FormAssertions.assertFieldIsNotFocused(html, "email");
    }

    /** The dates are shown to the user in the French format, day first. */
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

    /**
     * The input must not be nested inside another element: an input wrapped in a div loses its
     * "textbox" role in the accessibility tree, and screen readers stop announcing it as a field.
     * The label, the input and the reset link must therefore be siblings.
     */
    @Test
    void keepsTheInputOutOfAnyWrapperElement() throws Exception {
        givenCollaborators("DURAND Camille");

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

    /**
     * The acceptance criteria ask for a creation button on the listing.
     */
    @Test
    void offersACreationButtonOnTheListing() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nouveau collaborateur")))
                .andExpect(content().string(Matchers.containsString("href=\"/employees/new\"")));
    }

    /**
     * The acceptance criteria ask for a dedicated button for the collaborators who are available.
     */
    @Test
    void offersAButtonForTheCollaboratorsWhoAreAvailable() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Collaborateurs disponibles")))
                .andExpect(content().string(Matchers.containsString("href=\"/employees?available=true\"")));
    }

    /**
     * The availability is a criterion of the listing: it is given to the service, and it is kept
     * by the links of the panel.
     */
    @Test
    void asksTheServiceForTheCollaboratorsWhoAreAvailable() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees").param("available", "true"))
                .andExpect(status().isOk());

        verify(employeeService).search(null, null, null, true, 0);
    }

    /**
     * The listing of the collaborators who are available tells it: the badge is the one of a
     * collaborator who is available, and not the one of an active collaborator.
     */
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

    /**
     * The first field of the form takes the focus, so that the user can type without clicking
     * the field first. The other fields do not.
     */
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

        assertInputIsNotWrapped(html, "lastName");
        assertInputIsNotWrapped(html, "firstName");
        assertInputIsNotWrapped(html, "email");
        assertInputIsNotWrapped(html, "hireDate");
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

    /**
     * The rights of the administration are given by a checkbox, which the form binder knows as
     * the "admin" property.
     */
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

    /**
     * The last name, the first name, the email and the hire date are mandatory: the form is
     * displayed again, with the reason of the refusal.
     */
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

    /**
     * An administrator needs an account to reach the administration screens: the creation is
     * refused, and the reason is displayed under the password field.
     */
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

    /**
     * After a creation, the listing confirms it.
     */
    @Test
    void confirmsTheCreationOnTheListing() throws Exception {
        givenCollaborators("DURAND Camille");

        String html = render(get("/employees")
                .flashAttr("successMessage", "Le collaborateur « DURAND Camille » a été créé."));

        assertThat(html).contains("Le collaborateur « DURAND Camille » a été créé.");
    }

    /**
     * The sheet of a collaborator displays his identity, and the dates in the French format.
     */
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

    /**
     * The acceptance criteria ask for a clear separation between the assignments that are
     * running and the history: the three sections of the sheet carry them.
     */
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

    /**
     * The assignments that are not over can be edited, and the history cannot: the screen of the
     * edition is only offered on the assignments that are still running or coming.
     */
    @Test
    void offersTheEditionOfTheAssignmentsThatAreNotOver() throws Exception {
        givenACollaboratorSheet();

        String html = render(get("/employees/2"));

        assertThat(html).contains("href=\"/employees/2/assignments/11/edit\"");
        assertThat(html).contains("href=\"/employees/2/assignments/10/edit\"");
        assertThat(html).doesNotContain("href=\"/employees/2/assignments/9/edit\"");
    }

    /**
     * The criteria of the panel are given to the service, and they are the ones of the sheet of
     * the collaborator.
     */
    @Test
    void asksTheServiceForTheAssignmentsWithTheCriteria() throws Exception {
        givenACollaboratorSheet();

        mockMvc.perform(get("/employees/2").param("jobPosition", "Équipier polyvalent")
                        .param("startDate", "2024-01-01"))
                .andExpect(status().isOk());

        verify(assignmentService).findCollaboratorAssignments(2L, "Équipier polyvalent",
                LocalDate.of(2024, 1, 1), 0);
    }

    /**
     * A date that cannot be read is ignored, rather than refused: a mistyped date must not
     * break the page.
     */
    @Test
    void ignoresACriterionThatIsNotADate() throws Exception {
        givenACollaboratorSheet();

        mockMvc.perform(get("/employees/2").param("startDate", "hier"))
                .andExpect(status().isOk());

        verify(assignmentService).findCollaboratorAssignments(2L, null, null, 0);
    }

    /**
     * A collaborator that does not exist has no screen: the client is told that the page it asked
     * for does not exist.
     */
    @Test
    void answersNotFoundWhenTheCollaboratorDoesNotExist() throws Exception {
        when(employeeService.findById(99L)).thenThrow(new EmployeeNotFoundException(99L));

        mockMvc.perform(get("/employees/99"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    /**
     * The first field of the panel takes the focus, so that the user can type without clicking
     * the field first. The other field does not.
     */
    @Test
    void focusesTheFirstFieldOfTheFilterPanelOfTheSheet() throws Exception {
        givenACollaboratorSheet();

        String html = render(get("/employees/2"));

        FormAssertions.assertFieldIsFocused(html, "jobPosition");
        FormAssertions.assertFieldIsNotFocused(html, "startDate");
    }

    /**
     * The menu highlights the section of the page being displayed, so that the user always knows
     * where he is.
     */
    @Test
    void highlightsTheCollaboratorsSectionInTheMenuOfTheSheet() throws Exception {
        givenACollaboratorSheet();

        String html = render(get("/employees/2"));

        MenuAssertions.assertMenuHighlights(html, "Collaborateurs", "Restaurants", "Fonctions");
    }

    /**
     * The acceptance criteria ask for a detail view reachable from the listing: the card of the
     * collaborator opens his sheet.
     */
    @Test
    void linksEveryCollaboratorToHisSheet() throws Exception {
        givenCollaborators("DURAND Camille");

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/employees/1\"")));
    }

    /**
     * The listings show the same affordance to open a detail: the card is the link, it lights up
     * on hover and it carries the "Voir la fiche" label. The convention is traced, so that the
     * two listings cannot drift apart.
     */
    @Test
    void offersTheSameAffordanceAsTheListingOfTheRestaurants() throws Exception {
        givenCollaborators("DURAND Camille");

        String html = render(get("/employees"));

        assertThat(html).contains("Voir la fiche →");
        assertThat(html).contains("hover:bg-wacdo-yellowLight");
        assertThat(html).contains("focus-visible:ring-4");
    }

    /**
     * The form of the edition holds the values the collaborator carries, so that the
     * administrator edits what is there and not what he remembers of it.
     */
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

    /**
     * The password is never displayed: an empty field keeps the current one.
     */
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

    /**
     * An edition sent with a missing field is refused before the service is called: the form
     * is displayed again with the reason under the field.
     */
    @Test
    void refusesAnEditionWithAMissingField() throws Exception {
        String html = render(post("/employees/2").with(csrf())
                        .param("lastName", "LAITUE")
                        .param("firstName", "Alice")
                        .param("hireDate", "2019-05-13"));

        assertThat(html).contains("L’email du collaborateur est obligatoire");
    }

    /**
     * The email of another collaborator is refused: the reason is displayed under the field.
     */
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

    /**
     * An administrator needs a password: the reason is displayed under the field.
     */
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

    /**
     * The hire date cannot follow the first assignment of the collaborator: the reason is
     * displayed under the field.
     */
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

    /**
     * A collaborator that does not exist has no screen to edit: the client is told that the page
     * it asked for does not exist.
     */
    @Test
    void answersNotFoundWhenTheCollaboratorToEditDoesNotExist() throws Exception {
        when(employeeService.findById(99L)).thenThrow(new EmployeeNotFoundException(99L));

        mockMvc.perform(get("/employees/99/edit"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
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

        // Nothing may open an element between the label and the input.
        String between = html.substring(labelTag.end(), inputTag.start());
        assertThat(between).doesNotContain("<");
    }

    /**
     * The rendered page, with the HTML entities resolved.
     *
     * <p>Thymeleaf escapes the accented characters of an attribute value into named entities,
     * so the assertions read what the browser reads.
     *
     * @param request the request to render
     * @return the rendered page
     * @throws Exception when the request fails
     */
    private String render(MockHttpServletRequestBuilder request) throws Exception {
        return HtmlUtils.htmlUnescape(mockMvc.perform(request)
                .andReturn().getResponse().getContentAsString());
    }
}
