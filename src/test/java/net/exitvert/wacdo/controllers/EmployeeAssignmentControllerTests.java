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

import net.exitvert.wacdo.configurations.TimeConfiguration;
import net.exitvert.wacdo.models.AssignmentState;
import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.EditableAssignment;
import net.exitvert.wacdo.services.EmployeeUserDetailsService;
import net.exitvert.wacdo.services.EndDateBeforeStartDateException;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.JobPositionSummary;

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

    @Test
    void rendersTheFormOfTheAssignment() throws Exception {
        givenAnAssignment();

        mockMvc.perform(get("/employees/2/assignments/10/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("assignments/edit"))
                .andExpect(content().string(Matchers.containsString("Modifier l'affectation")))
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
}
