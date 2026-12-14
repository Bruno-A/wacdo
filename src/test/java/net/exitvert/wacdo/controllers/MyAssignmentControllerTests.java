package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import net.exitvert.wacdo.configurations.CollaboratorPrincipal;
import net.exitvert.wacdo.models.AssignmentState;
import net.exitvert.wacdo.models.Role;
import net.exitvert.wacdo.services.AssignmentService;
import net.exitvert.wacdo.services.CollaboratorAssignmentSummary;
import net.exitvert.wacdo.services.CollaboratorAssignments;
import net.exitvert.wacdo.services.EmployeeUserDetailsService;

@WebMvcTest(MyAssignmentController.class)
@AutoConfigureMockMvc
class MyAssignmentControllerTests {

    private static final Long ALICE_ID = 2L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssignmentService assignmentService;

    /**
     * The collaborators are read from the database to authenticate them. The test does not log
     * anybody in, but the real service replaces the in-memory user Spring Boot would create
     * otherwise.
     */
    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    private void givenTheAssignmentsOfAlice() {
        CollaboratorAssignmentSummary current = new CollaboratorAssignmentSummary(1L, "WacDO Bordeaux - Lac", "Bordeaux",
                "Équipier polyvalent", LocalDate.of(2025, 2, 1), null, AssignmentState.ONGOING);
        CollaboratorAssignmentSummary history = new CollaboratorAssignmentSummary(2L, "WacDO Paris - Bastille", "Paris",
                "Équipier polyvalent", LocalDate.of(2022, 6, 20), LocalDate.of(2024, 12, 31),
                AssignmentState.ENDED);

        when(assignmentService.findMyAssignments(eq(ALICE_ID), anyInt()))
                .thenReturn(new CollaboratorAssignments(List.of(), List.of(current),
                        new PageImpl<>(List.of(history), PageRequest.of(0, 10), 1)));
    }

    private static CollaboratorPrincipal alice() {
        return new CollaboratorPrincipal(ALICE_ID, "alice.laitue@wacdo.fr", Role.COLLAB, "hash");
    }

    /**
     * The screen shows the assignments of the connected collaborator, and the history says when
     * the assignment ended.
     */
    @Test
    void rendersTheAssignmentsOfTheConnectedCollaborator() throws Exception {
        givenTheAssignmentsOfAlice();

        mockMvc.perform(get("/my-assignments").with(user(alice())))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Mes affectations")))
                .andExpect(content().string(Matchers.containsString("WacDO Bordeaux - Lac")))
                .andExpect(content().string(Matchers.containsString("WacDO Paris - Bastille")))
                .andExpect(content().string(Matchers.containsString("Équipier polyvalent")))
                // the dates are shown in the French format
                .andExpect(content().string(Matchers.containsString("01/02/2025")))
                .andExpect(content().string(Matchers.containsString("31/12/2024")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("2025-02-01"))));
    }

    /**
     * The collaborator is the connected one: the session holds his identifier, and nothing in
     * the request can ask for the assignments of somebody else.
     */
    @Test
    void asksTheServiceForTheAssignmentsOfTheConnectedCollaborator() throws Exception {
        givenTheAssignmentsOfAlice();

        mockMvc.perform(get("/my-assignments").with(user(alice())))
                .andExpect(status().isOk());

        verify(assignmentService).findMyAssignments(ALICE_ID, 0);
    }

    /**
     * The screen is read-only: it offers no button to change an assignment.
     */
    @Test
    void rendersAReadOnlyScreen() throws Exception {
        givenTheAssignmentsOfAlice();

        String html = mockMvc.perform(get("/my-assignments").with(user(alice())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).doesNotContain("Supprimer").doesNotContain("Modifier");
    }

    /**
     * An assignment that goes on shows the day the collaborator joined the restaurant.
     */
    @Test
    void showsTheStartDateOfAnAssignmentThatGoesOn() throws Exception {
        givenTheAssignmentsOfAlice();

        String html = mockMvc.perform(get("/my-assignments").with(user(alice())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("depuis le").contains("01/02/2025").doesNotContain("au 31/12/2024");
    }

    /**
     * An assignment that ends in the future shows its whole period: the administrator prepared
     * the rotation in advance, and the collaborator leaves the restaurant on that day.
     */
    @Test
    void showsThePeriodOfAnAssignmentThatEndsInTheFuture() throws Exception {
        CollaboratorAssignmentSummary bounded = new CollaboratorAssignmentSummary(3L, "WacDO Bordeaux - Lac", "Bordeaux",
                "Équipier polyvalent", LocalDate.of(2025, 2, 1), LocalDate.of(2027, 1, 26),
                AssignmentState.ONGOING);

        when(assignmentService.findMyAssignments(eq(ALICE_ID), anyInt()))
                .thenReturn(new CollaboratorAssignments(List.of(), List.of(bounded),
                        new PageImpl<>(List.of(), PageRequest.of(0, 10), 0)));

        String html = mockMvc.perform(get("/my-assignments").with(user(alice())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("01/02/2025").contains("26/01/2027").doesNotContain("depuis le");
    }

    /**
     * An assignment that has not started yet shows the day it starts, and the whole period when
     * the end is known.
     */
    @Test
    void showsTheStartDateOfAnAssignmentThatHasNotStartedYet() throws Exception {
        CollaboratorAssignmentSummary planned = new CollaboratorAssignmentSummary(4L, "WacDO Nantes - Graslin", "Nantes",
                "Équipier polyvalent", LocalDate.of(2027, 1, 27), null, AssignmentState.PLANNED);

        when(assignmentService.findMyAssignments(eq(ALICE_ID), anyInt()))
                .thenReturn(new CollaboratorAssignments(List.of(planned), List.of(),
                        new PageImpl<>(List.of(), PageRequest.of(0, 10), 0)));

        String html = mockMvc.perform(get("/my-assignments").with(user(alice())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("à partir du").contains("27/01/2027");
    }

    /**
     * A collaborator reaches no section of the administration.
     */
    @Test
    void offersNoSectionOfTheAdministrationToACollaborator() throws Exception {
        givenTheAssignmentsOfAlice();

        String html = mockMvc.perform(get("/my-assignments").with(user(alice())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).doesNotContain(">Restaurants<").doesNotContain(">Collaborateurs<")
                .doesNotContain(">Fonctions<");
    }

    /**
     * The screen of the own assignments is in the menu of the connected collaborator.
     */
    @Test
    void offersTheScreenInTheMenu() throws Exception {
        givenTheAssignmentsOfAlice();

        String html = mockMvc.perform(get("/my-assignments").with(user(alice())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Mes affectations").contains("href=\"/my-assignments\"");
    }

    /**
     * The screen stays behind the authentication.
     *
     * <p>The slice of the test does not load the chain of the application, which answers a
     * redirection to the login page; the real chain is covered by
     * {@code SecurityConfigurationTests}.
     */
    @Test
    void refusesAnAnonymousVisitor() throws Exception {
        mockMvc.perform(get("/my-assignments"))
                .andExpect(status().is4xxClientError());
    }

    /**
     * The screen reads the identifier of the connected collaborator in the session: an
     * authenticated user who is not a collaborator of the application has no identifier to
     * read, and the screen is refused.
     */
    @Test
    void refusesAUserWhoIsNotACollaboratorPrincipal() throws Exception {
        mockMvc.perform(get("/my-assignments").with(user("alice.laitue@wacdo.fr").roles("COLLAB")))
                .andExpect(status().isForbidden());
    }
}
