package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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
import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.util.HtmlUtils;

import net.exitvert.wacdo.configurations.TimeConfiguration;
import net.exitvert.wacdo.models.AssignmentState;
import net.exitvert.wacdo.services.AssignmentNotFoundException;
import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.AssignmentSummary;
import net.exitvert.wacdo.services.ClosedAssignmentException;
import net.exitvert.wacdo.services.DuplicateAssignmentException;
import net.exitvert.wacdo.services.EditableAssignment;
import net.exitvert.wacdo.services.EmployeeDetail;
import net.exitvert.wacdo.services.EmployeeNotFoundException;
import net.exitvert.wacdo.services.EmployeeService;
import net.exitvert.wacdo.services.EmployeeUserDetailsService;
import net.exitvert.wacdo.services.EndDateBeforeStartDateException;
import net.exitvert.wacdo.services.JobPositionNotFoundException;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.JobPositionSummary;
import net.exitvert.wacdo.services.RestaurantNotFoundException;
import net.exitvert.wacdo.services.RestaurantService;
import net.exitvert.wacdo.services.RestaurantSummary;
import net.exitvert.wacdo.services.StartDateBeforeHireDateException;

@WebMvcTest(EmployeeAssignmentController.class)
@AutoConfigureMockMvc
@Import(TimeConfiguration.class)
@WithMockUser(roles = "ADMIN")
class EmployeeAssignmentControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssignmentService assignmentService;

    @MockitoBean
    private JobPositionService jobPositionService;

    /**
     * The form of a new assignment offers the restaurants the collaborator can join, and it
     * displays the collaborator himself.
     */
    @MockitoBean
    private RestaurantService restaurantService;

    @MockitoBean
    private EmployeeService employeeService;

    /**
     * The collaborators are read from the database to authenticate them. The test does not log
     * anybody in, but the real service replaces the in-memory user Spring Boot would create
     * otherwise.
     */
    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    /**
     * The assignment of the collaborator, and the job positions the administrator chooses from.
     */
    private void givenAnAssignment() {
        EditableAssignment assignment = new EditableAssignment(10L, "DURAND Camille", "WacDO Paris - Bastille",
                1L, "Équipier polyvalent", LocalDate.of(2026, 2, 1), null, AssignmentState.ONGOING);

        when(assignmentService.findEditable(2L, 10L)).thenReturn(assignment);
        when(jobPositionService.findAll()).thenReturn(List.of(new JobPositionSummary(1L, "Équipier polyvalent")));
    }

    /**
     * The form of a new assignment: the collaborator of the path, the restaurants he can join and
     * the job positions.
     */
    private void givenANewAssignmentForm() {
        when(employeeService.findById(2L)).thenReturn(new EmployeeDetail(2L, "DURAND", "Camille",
                "camille.durand@wacdo.fr", LocalDate.of(2021, 3, 15), false, null, null));
        when(restaurantService.findAll()).thenReturn(List.of(
                new RestaurantSummary(4L, "WacDO Bordeaux - Lac", "5 Quai des Chartrons", "33000", "Bordeaux"),
                new RestaurantSummary(1L, "WacDO Paris - Bastille", "12 Rue de la Roquette", "75011", "Paris")));
        when(jobPositionService.findAll()).thenReturn(List.of(new JobPositionSummary(1L, "Équipier polyvalent")));
    }

    /**
     * The collaborator is the one of the path: he is displayed on the form, and he cannot be
     * changed by the request.
     */
    @Test
    void rendersTheFormOfANewAssignment() throws Exception {
        givenANewAssignmentForm();

        mockMvc.perform(get("/employees/2/assignments/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("assignments/new"))
                .andExpect(content().string(Matchers.containsString("DURAND Camille")))
                .andExpect(content().string(Matchers.containsString("WacDO Bordeaux - Lac")))
                .andExpect(content().string(Matchers.containsString("Équipier polyvalent")))
                .andExpect(content().string(Matchers.containsString("Date de début")));
    }

    /**
     * The assignment joins the collaborator of the path to the chosen restaurant, and the browser
     * is sent back to his sheet.
     */
    @Test
    void createsAnAssignmentForTheCollaborator() throws Exception {
        givenANewAssignmentForm();

        when(assignmentService.create(any(), any(), any(), any()))
                .thenReturn(new AssignmentSummary(30L, 2L, "DURAND", "Camille", "Équipier polyvalent",
                        LocalDate.of(2026, 2, 1), null, AssignmentState.ONGOING));

        mockMvc.perform(post("/employees/2/assignments").with(csrf())
                        .param("restaurantId", "4")
                        .param("jobPositionId", "1")
                        .param("startDate", "2026-02-01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees/2"));

        verify(assignmentService).create(4L, 2L, 1L, LocalDate.of(2026, 2, 1));
    }

    /**
     * A restaurant that does not exist has no team to complete: the reason is displayed under
     * the field.
     */
    @Test
    void refusesAnUnknownRestaurant() throws Exception {
        givenANewAssignmentForm();

        when(assignmentService.create(any(), any(), any(), any()))
                .thenThrow(new RestaurantNotFoundException(99L));

        String html = render(post("/employees/2/assignments").with(csrf())
                        .param("restaurantId", "99")
                        .param("jobPositionId", "1")
                        .param("startDate", "2026-02-01"));

        assertThat(html).contains("Aucun restaurant ne porte l’identifiant 99");
    }

    /**
     * A job position that does not exist cannot be taken: the reason is displayed under the
     * field.
     */
    @Test
    void refusesAnUnknownJobPosition() throws Exception {
        givenANewAssignmentForm();

        when(assignmentService.create(any(), any(), any(), any()))
                .thenThrow(new JobPositionNotFoundException(99L));

        String html = render(post("/employees/2/assignments").with(csrf())
                        .param("restaurantId", "4")
                        .param("jobPositionId", "99")
                        .param("startDate", "2026-02-01"));

        assertThat(html).contains("Aucune fonction ne porte l’identifiant 99");
    }

    /**
     * An assignment starts on a day: the reason is displayed under the field.
     */
    @Test
    void refusesAMissingStartDate() throws Exception {
        givenANewAssignmentForm();

        String html = render(post("/employees/2/assignments").with(csrf())
                        .param("restaurantId", "4")
                        .param("jobPositionId", "1"));

        assertThat(html).contains("La date de début est obligatoire");
    }

    /**
     * A collaborator cannot be in post before the day he joined the company: the reason is
     * displayed under the field.
     */
    @Test
    void refusesAStartDateBeforeTheHireDate() throws Exception {
        givenANewAssignmentForm();

        when(assignmentService.create(any(), any(), any(), any()))
                .thenThrow(new StartDateBeforeHireDateException(LocalDate.of(2020, 1, 1), "DURAND Camille",
                        LocalDate.of(2021, 3, 15)));

        String html = render(post("/employees/2/assignments").with(csrf())
                        .param("restaurantId", "4")
                        .param("jobPositionId", "1")
                        .param("startDate", "2020-01-01"));

        assertThat(html).contains("ne peut pas précéder la date d’embauche");
    }

    /**
     * A collaborator cannot be twice in the same team on the same day: the reason is displayed
     * under the field.
     */
    @Test
    void refusesASecondAssignmentInTheSameRestaurant() throws Exception {
        givenANewAssignmentForm();

        when(assignmentService.create(any(), any(), any(), any()))
                .thenThrow(new DuplicateAssignmentException("DURAND Camille", "WacDO Bordeaux - Lac"));

        String html = render(post("/employees/2/assignments").with(csrf())
                        .param("restaurantId", "4")
                        .param("jobPositionId", "1")
                        .param("startDate", "2026-02-01"));

        assertThat(html).contains("DURAND Camille");
    }

    @Test
    void rendersTheFormOfTheAssignment() throws Exception {
        givenAnAssignment();

        mockMvc.perform(get("/employees/2/assignments/10/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("assignments/edit"))
                .andExpect(content().string(Matchers.containsString("Modifier l’affectation")))
                .andExpect(content().string(Matchers.containsString("DURAND Camille")))
                .andExpect(content().string(Matchers.containsString("WacDO Paris - Bastille")))
                .andExpect(content().string(Matchers.containsString("Équipier polyvalent")))
                .andExpect(content().string(Matchers.containsString("Date de fin")));
    }

    /**
     * The assignment is edited with its job position, its start date and its end date. The
     * browser is sent back to the sheet of the collaborator, which is where the edition comes
     * from.
     */
    @Test
    void editsTheAssignment() throws Exception {
        givenAnAssignment();

        mockMvc.perform(post("/employees/2/assignments/10").with(csrf())
                        .param("jobPositionId", "1")
                        .param("startDate", "2026-02-01")
                        .param("endDate", "2027-02-28"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees/2"));

        verify(assignmentService).edit(2L, 10L, 1L, LocalDate.of(2026, 2, 1), LocalDate.of(2027, 2, 28));
    }

    /**
     * The form is cancelled with a link back to the sheet of the collaborator.
     */
    @Test
    void cancelsTheEditionBackToTheSheetOfTheCollaborator() throws Exception {
        givenAnAssignment();

        mockMvc.perform(get("/employees/2/assignments/10/edit"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/employees/2\"")));
    }

    /**
     * An assignment is a period: it cannot end before it starts. The form is displayed again,
     * with the reason of the refusal.
     */
    @Test
    void refusesAnEndDateBeforeTheStartDate() throws Exception {
        givenAnAssignment();
        when(assignmentService.edit(any(), any(), any(), any(), any()))
                .thenThrow(new EndDateBeforeStartDateException(LocalDate.of(2027, 3, 1), LocalDate.of(2027, 2, 28)));

        String html = mockMvc.perform(post("/employees/2/assignments/10").with(csrf())
                        .param("jobPositionId", "1")
                        .param("startDate", "2027-03-01")
                        .param("endDate", "2027-02-28"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("ne peut pas précéder la date de début");
    }

    /**
     * An edition sent with a missing field is refused before the service is called: the form is
     * displayed again with the reason under the field.
     */
    @Test
    void refusesAnEditionWithAMissingField() throws Exception {
        givenAnAssignment();

        String html = mockMvc.perform(post("/employees/2/assignments/10").with(csrf())
                        .param("startDate", "2026-02-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("assignments/edit"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("La fonction est obligatoire");
    }

    /**
     * A job position that does not exist cannot be taken by the edition: the reason is
     * displayed under the field.
     */
    @Test
    void refusesToEditWithAnUnknownJobPosition() throws Exception {
        givenAnAssignment();

        when(assignmentService.edit(any(), any(), any(), any(), any()))
                .thenThrow(new JobPositionNotFoundException(99L));

        String html = mockMvc.perform(post("/employees/2/assignments/10").with(csrf())
                        .param("jobPositionId", "99")
                        .param("startDate", "2026-02-01"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Aucune fonction ne porte l’identifiant 99");
    }

    /**
     * The edited assignment cannot start before the hire date of the collaborator: the reason
     * is displayed under the field.
     */
    @Test
    void refusesToEditBeforeTheHireDate() throws Exception {
        givenAnAssignment();

        when(assignmentService.edit(any(), any(), any(), any(), any()))
                .thenThrow(new StartDateBeforeHireDateException(LocalDate.of(2020, 1, 1), "DURAND Camille",
                        LocalDate.of(2021, 3, 15)));

        String html = mockMvc.perform(post("/employees/2/assignments/10").with(csrf())
                        .param("jobPositionId", "1")
                        .param("startDate", "2020-01-01"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("ne peut pas précéder la date d’embauche");
    }

    /**
     * The edited assignment cannot overlap another one of the collaborator in the same
     * restaurant: the reason is displayed under the field.
     */
    @Test
    void refusesToEditOverAnotherAssignment() throws Exception {
        givenAnAssignment();

        when(assignmentService.edit(any(), any(), any(), any(), any()))
                .thenThrow(new DuplicateAssignmentException("DURAND Camille", "WacDO Paris - Bastille"));

        String html = mockMvc.perform(post("/employees/2/assignments/10").with(csrf())
                        .param("jobPositionId", "1")
                        .param("startDate", "2026-02-01"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("a déjà une affectation dans le restaurant");
    }

    /**
     * An assignment that does not exist has no edition screen: the client is told that the page
     * does not exist.
     */
    @Test
    void answersNotFoundForAnUnknownAssignment() throws Exception {
        when(assignmentService.findEditable(2L, 99L)).thenThrow(new AssignmentNotFoundException(99L));

        mockMvc.perform(get("/employees/2/assignments/99/edit"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(Matchers.containsString("404 — Page introuvable")));
    }

    /**
     * An assignment that is over is the history of the collaborator: it has no edition screen
     * either.
     */
    @Test
    void answersNotFoundForAClosedAssignment() throws Exception {
        when(assignmentService.findEditable(2L, 10L))
                .thenThrow(new ClosedAssignmentException("DURAND Camille", "WacDO Paris - Bastille"));

        mockMvc.perform(get("/employees/2/assignments/10/edit"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(Matchers.containsString("404 — Page introuvable")));
    }

    /**
     * A collaborator that does not exist has no assignment screen.
     */
    @Test
    void answersNotFoundForAnUnknownCollaborator() throws Exception {
        when(employeeService.findById(999L)).thenThrow(new EmployeeNotFoundException(999L));

        mockMvc.perform(get("/employees/999/assignments/new"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(Matchers.containsString("404 — Page introuvable")));
    }

    /**
     * The first field of the form takes the focus, so that the user can type without clicking
     * the field first.
     */
    @Test
    void focusesTheFirstFieldOfTheForm() throws Exception {
        givenAnAssignment();

        String html = mockMvc.perform(get("/employees/2/assignments/10/edit"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "jobPositionId");
        FormAssertions.assertFieldIsNotFocused(html, "startDate");
        FormAssertions.assertFieldIsNotFocused(html, "endDate");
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
