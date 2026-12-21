package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.util.HtmlUtils;

import net.exitvert.wacdo.configurations.TimeConfiguration;
import net.exitvert.wacdo.models.AssignmentState;
import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.AssignmentSummary;
import net.exitvert.wacdo.services.DuplicateAssignmentException;
import net.exitvert.wacdo.services.EmployeeNotFoundException;
import net.exitvert.wacdo.services.EmployeeService;
import net.exitvert.wacdo.services.EmployeeSummary;
import net.exitvert.wacdo.services.EmployeeUserDetailsService;
import net.exitvert.wacdo.services.JobPositionNotFoundException;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.JobPositionSummary;
import net.exitvert.wacdo.services.RestaurantDetail;
import net.exitvert.wacdo.services.RestaurantNotFoundException;
import net.exitvert.wacdo.services.RestaurantService;
import net.exitvert.wacdo.services.StartDateBeforeHireDateException;

@WebMvcTest(AssignmentController.class)
@AutoConfigureMockMvc
@Import(TimeConfiguration.class)
@WithMockUser(roles = "ADMIN")
class AssignmentControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssignmentService assignmentService;

    @MockitoBean
    private RestaurantService restaurantService;

    @MockitoBean
    private EmployeeService employeeService;

    @MockitoBean
    private JobPositionService jobPositionService;

    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    private void givenTheRestaurantAndTheChoices() {
        RestaurantDetail detail = new RestaurantDetail(1L, "WacDO Paris - Bastille", "12 Rue de la Roquette",
                "75011", "Paris", LocalDateTime.of(2026, 1, 12, 9, 30), LocalDateTime.of(2026, 1, 12, 9, 30));
        when(restaurantService.findById(1L)).thenReturn(detail);

        when(employeeService.findAssignable(1L)).thenReturn(List.of(
                new EmployeeSummary(2L, "DURAND", "Camille", "camille.durand@wacdo.fr",
                        LocalDate.of(2021, 3, 15), false)));
        when(jobPositionService.findAll()).thenReturn(List.of(new JobPositionSummary(1L, "Équipier polyvalent")));
    }

    @Test
    void rendersTheFormOfTheRestaurant() throws Exception {
        givenTheRestaurantAndTheChoices();

        mockMvc.perform(get("/restaurants/1/assignments/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("assignments/form"))
                .andExpect(content().string(Matchers.containsString("Nouvelle affectation")))
                .andExpect(content().string(Matchers.containsString("WacDO Paris - Bastille")))
                .andExpect(content().string(Matchers.containsString("DURAND Camille")))
                .andExpect(content().string(Matchers.containsString("Équipier polyvalent")))
                .andExpect(content().string(Matchers.containsString("Date de début")));
    }

    @Test
    void displaysTheRestaurantOfTheScreen() throws Exception {
        givenTheRestaurantAndTheChoices();

        String html = render(get("/restaurants/1/assignments/new"));

        assertThat(html).contains("WacDO Paris - Bastille");
        assertThat(html).doesNotContain("name=\"restaurantId\"");
    }

    @Test
    void showsTheHireDateOfTheCollaborators() throws Exception {
        givenTheRestaurantAndTheChoices();

        String html = render(get("/restaurants/1/assignments/new"));

        assertThat(html).contains("DURAND Camille — embauche le 15/03/2021");
    }

    @Test
    void focusesTheFirstFieldOfTheForm() throws Exception {
        givenTheRestaurantAndTheChoices();

        String html = render(get("/restaurants/1/assignments/new"));

        FormAssertions.assertFieldIsFocused(html, "employeeId");
        FormAssertions.assertFieldIsNotFocused(html, "jobPositionId");
        FormAssertions.assertFieldIsNotFocused(html, "startDate");
    }

    @Test
    void keepsTheFieldsOutOfAnyWrapperElement() throws Exception {
        givenTheRestaurantAndTheChoices();

        String html = render(get("/restaurants/1/assignments/new"));

        FormAssertions.assertFieldIsNotWrapped(html, "employeeId");
        FormAssertions.assertFieldIsNotWrapped(html, "jobPositionId");
        FormAssertions.assertFieldIsNotWrapped(html, "startDate");
    }

    @Test
    void createsTheAssignmentAndGoesBackToTheRestaurant() throws Exception {
        givenTheRestaurantAndTheChoices();
        when(assignmentService.create(eq(1L), eq(2L), eq(1L), eq(LocalDate.of(2026, 2, 1))))
                .thenReturn(new AssignmentSummary(10L, 2L, "DURAND", "Camille", "Équipier polyvalent",
                        LocalDate.of(2026, 2, 1), null, AssignmentState.ONGOING));

        mockMvc.perform(post("/restaurants/1/assignments").with(csrf())
                        .param("employeeId", "2")
                        .param("jobPositionId", "1")
                        .param("startDate", "2026-02-01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/restaurants/1"))
                .andExpect(result -> assertThat(result.getFlashMap().get("successMessage")).asString()
                        .contains("DURAND Camille"));
    }

    @Test
    void refusesToCreateAnAssignmentWithoutAMandatoryField() throws Exception {
        givenTheRestaurantAndTheChoices();

        String html = render(post("/restaurants/1/assignments").with(csrf())
                .param("jobPositionId", "1")
                .param("startDate", "2026-02-01"));

        assertThat(html).contains("Le collaborateur est obligatoire.");
        assertThat(html).contains("Nouvelle affectation");

        verify(assignmentService, never()).create(any(), any(), any(), any());
    }

    @Test
    void refusesToCreateAnAssignmentForAnUnknownCollaborator() throws Exception {
        givenTheRestaurantAndTheChoices();
        when(assignmentService.create(any(), any(), any(), any())).thenThrow(new EmployeeNotFoundException(999L));

        String html = render(post("/restaurants/1/assignments").with(csrf())
                .param("employeeId", "999")
                .param("jobPositionId", "1")
                .param("startDate", "2026-02-01"));

        assertThat(html).contains("Aucun collaborateur ne porte l’identifiant 999");
    }

    @Test
    void refusesToCreateAnAssignmentForAnUnknownJobPosition() throws Exception {
        givenTheRestaurantAndTheChoices();
        when(assignmentService.create(any(), any(), any(), any())).thenThrow(new JobPositionNotFoundException(999L));

        String html = render(post("/restaurants/1/assignments").with(csrf())
                .param("employeeId", "2")
                .param("jobPositionId", "999")
                .param("startDate", "2026-02-01"));

        assertThat(html).contains("Aucune fonction ne porte l’identifiant 999");
    }

    @Test
    void refusesToCreateAnAssignmentBeforeTheHireDate() throws Exception {
        givenTheRestaurantAndTheChoices();
        when(assignmentService.create(any(), any(), any(), any()))
                .thenThrow(new StartDateBeforeHireDateException(LocalDate.of(2020, 1, 1), "DURAND Camille",
                        LocalDate.of(2021, 3, 15)));

        String html = render(post("/restaurants/1/assignments").with(csrf())
                .param("employeeId", "2")
                .param("jobPositionId", "1")
                .param("startDate", "2020-01-01"));

        assertThat(html).contains(
                "La date de début ne peut pas précéder la date d’embauche de DURAND Camille : 15/03/2021.");
    }

    @Test
    void refusesToCreateASecondAssignmentInTheSameRestaurant() throws Exception {
        givenTheRestaurantAndTheChoices();
        when(assignmentService.create(any(), any(), any(), any()))
                .thenThrow(new DuplicateAssignmentException("DURAND Camille", "WacDO Paris - Bastille"));

        String html = render(post("/restaurants/1/assignments").with(csrf())
                .param("employeeId", "2")
                .param("jobPositionId", "1")
                .param("startDate", "2026-02-01"));

        assertThat(html).contains("Le collaborateur « DURAND Camille » a déjà une affectation "
                + "dans le restaurant « WacDO Paris - Bastille » sur cette période.");
    }

    @Test
    void answersNotFoundWhenTheRestaurantDoesNotExist() throws Exception {
        when(restaurantService.findById(1L)).thenThrow(new RestaurantNotFoundException(1L));

        mockMvc.perform(get("/restaurants/1/assignments/new"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    private String render(MockHttpServletRequestBuilder request) throws Exception {
        return HtmlUtils.htmlUnescape(mockMvc.perform(request)
                .andReturn().getResponse().getContentAsString());
    }
}
