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

    @MockitoBean
    private RestaurantService restaurantService;

    @MockitoBean
    private EmployeeService employeeService;

    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    private void givenAnAssignment() {
        EditableAssignment assignment = new EditableAssignment(10L, "DURAND Camille", "WacDO Paris - Bastille",
                1L, "Équipier polyvalent", LocalDate.of(2026, 2, 1), null, AssignmentState.ONGOING);

        when(assignmentService.findEditable(2L, 10L)).thenReturn(assignment);
        when(jobPositionService.findAll()).thenReturn(List.of(new JobPositionSummary(1L, "Équipier polyvalent")));
    }

    private void givenANewAssignmentForm() {
        when(employeeService.findById(2L)).thenReturn(new EmployeeDetail(2L, "DURAND", "Camille",
                "camille.durand@wacdo.fr", LocalDate.of(2021, 3, 15), false, null, null));
        when(restaurantService.findAll()).thenReturn(List.of(
                new RestaurantSummary(4L, "WacDO Bordeaux - Lac", "5 Quai des Chartrons", "33000", "Bordeaux"),
                new RestaurantSummary(1L, "WacDO Paris - Bastille", "12 Rue de la Roquette", "75011", "Paris")));
        when(jobPositionService.findAll()).thenReturn(List.of(new JobPositionSummary(1L, "Équipier polyvalent")));
    }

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

    @Test
    void refusesAMissingStartDate() throws Exception {
        givenANewAssignmentForm();

        String html = render(post("/employees/2/assignments").with(csrf())
                        .param("restaurantId", "4")
                        .param("jobPositionId", "1"));

        assertThat(html).contains("La date de début est obligatoire");
    }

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

    @Test
    void cancelsTheEditionBackToTheSheetOfTheCollaborator() throws Exception {
        givenAnAssignment();

        mockMvc.perform(get("/employees/2/assignments/10/edit"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/employees/2\"")));
    }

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

    @Test
    void answersNotFoundForAnUnknownAssignment() throws Exception {
        when(assignmentService.findEditable(2L, 99L)).thenThrow(new AssignmentNotFoundException(99L));

        mockMvc.perform(get("/employees/2/assignments/99/edit"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(Matchers.containsString("404 — Page introuvable")));
    }

    @Test
    void answersNotFoundForAClosedAssignment() throws Exception {
        when(assignmentService.findEditable(2L, 10L))
                .thenThrow(new ClosedAssignmentException("DURAND Camille", "WacDO Paris - Bastille"));

        mockMvc.perform(get("/employees/2/assignments/10/edit"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(Matchers.containsString("404 — Page introuvable")));
    }

    @Test
    void answersNotFoundForAnUnknownCollaborator() throws Exception {
        when(employeeService.findById(999L)).thenThrow(new EmployeeNotFoundException(999L));

        mockMvc.perform(get("/employees/999/assignments/new"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(Matchers.containsString("404 — Page introuvable")));
    }

    @Test
    void focusesTheFirstFieldOfTheForm() throws Exception {
        givenAnAssignment();

        String html = mockMvc.perform(get("/employees/2/assignments/10/edit"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "jobPositionId");
        FormAssertions.assertFieldIsNotFocused(html, "startDate");
        FormAssertions.assertFieldIsNotFocused(html, "endDate");
    }

    private String render(MockHttpServletRequestBuilder request) throws Exception {
        return HtmlUtils.htmlUnescape(mockMvc.perform(request)
                .andReturn().getResponse().getContentAsString());
    }
}
