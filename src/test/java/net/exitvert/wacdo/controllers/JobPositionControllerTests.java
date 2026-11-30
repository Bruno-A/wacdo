package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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

import net.exitvert.wacdo.services.DuplicateJobPositionTitleException;
import net.exitvert.wacdo.services.EmployeeUserDetailsService;
import net.exitvert.wacdo.services.JobPositionNotFoundException;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.JobPositionSummary;

@WebMvcTest(JobPositionController.class)
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class JobPositionControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobPositionService jobPositionService;

    /**
     * The collaborators are read from the database to authenticate them. The test does not
     * log anybody in, but the real service replaces the in-memory user Spring Boot would
     * create otherwise.
     */
    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    private void givenJobPositions(String... titles) {
        List<JobPositionSummary> jobPositions = List.of(titles).stream()
                .map(title -> new JobPositionSummary(1L, title))
                .toList();
        when(jobPositionService.search(any(), anyInt()))
                .thenReturn(new PageImpl<>(jobPositions, PageRequest.of(0, 10), 3));
    }

    @Test
    void rendersTheListWithoutAnyResetLinkWhenNoCriterionIsApplied() throws Exception {
        givenJobPositions("Équipier polyvalent");

        mockMvc.perform(get("/job-positions"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Équipier polyvalent")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Réinitialiser le filtre"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString(">Réinitialiser<"))));
    }

    /**
     * The card of a job position lights up on hover, like the cards of the other listings. It
     * carries no "Voir la fiche" label: a function has no detail screen, and its only action is
     * the edition.
     */
    @Test
    void lightsTheCardUpOnHover() throws Exception {
        givenJobPositions("Équipier polyvalent");

        String html = render(get("/job-positions"));

        assertThat(html).contains("hover:bg-wacdo-yellowLight");
        assertThat(html).doesNotContain("Voir la fiche →");
    }

    @Test
    void offersAResetLinkOnEachAppliedCriterion() throws Exception {
        givenJobPositions("Équipier polyvalent");

        mockMvc.perform(get("/job-positions").param("title", "Équipier"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Réinitialiser le filtre Intitulé")));
    }

    @Test
    void theResetLinkOfACriterionDropsThatCriterion() throws Exception {
        givenJobPositions("Équipier polyvalent");

        mockMvc.perform(get("/job-positions").param("title", "Équipier"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        Matchers.containsString("href=\"/job-positions\"")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("?title="))));
    }

    @Test
    void offersAGlobalResetWhenACriterionIsApplied() throws Exception {
        givenJobPositions("Équipier polyvalent");

        mockMvc.perform(get("/job-positions").param("title", "Équipier"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/job-positions\"")))
                .andExpect(content().string(Matchers.containsString("Réinitialiser")));
    }

    @Test
    void doesNotFailOnANegativePageNumber() throws Exception {
        givenJobPositions("Équipier polyvalent");

        mockMvc.perform(get("/job-positions").param("page", "-1"))
                .andExpect(status().isOk());
    }

    /**
     * The menu highlights the section of the page being displayed, so that the user always
     * knows where he is.
     */
    @Test
    void highlightsTheJobPositionsSectionInTheMenu() throws Exception {
        givenJobPositions("Équipier polyvalent");

        String html = mockMvc.perform(get("/job-positions"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuHighlights(html, "Fonctions", "Restaurants", "Collaborateurs");
    }

    /**
     * The input must not be nested inside another element: an input wrapped in a div loses its
     * "textbox" role in the accessibility tree, and screen readers stop announcing it as a field.
     * The label, the input and the reset link must therefore be siblings.
     */
    @Test
    void keepsTheInputOutOfAnyWrapperElement() throws Exception {
        givenJobPositions("Équipier polyvalent");

        String html = mockMvc.perform(get("/job-positions").param("title", "Équipier"))
                .andReturn().getResponse().getContentAsString();

        assertInputIsNotWrapped(html);
    }

    /**
     * The first field of the form takes the focus, so that the user can type without clicking
     * the field first.
     */
    @Test
    void focusesTheFirstFieldOfTheFilterPanel() throws Exception {
        givenJobPositions("Équipier polyvalent");

        String html = mockMvc.perform(get("/job-positions"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "title");
    }

    /**
     * The acceptance criteria ask for a creation button on the listing.
     */
    @Test
    void offersACreationButtonOnTheListing() throws Exception {
        givenJobPositions("Équipier polyvalent");

        mockMvc.perform(get("/job-positions"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nouvelle fonction")))
                .andExpect(content().string(Matchers.containsString("href=\"/job-positions/new\"")));
    }

    /**
     * The acceptance criteria ask for an edition button on each job position.
     */
    @Test
    void offersAnEditionButtonOnEachJobPosition() throws Exception {
        when(jobPositionService.search(any(), anyInt()))
                .thenReturn(new PageImpl<>(List.of(new JobPositionSummary(7L, "Équipier polyvalent")),
                        PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/job-positions"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Modifier")))
                .andExpect(content().string(Matchers.containsString("href=\"/job-positions/7/edit\"")));
    }

    @Test
    void rendersTheCreationForm() throws Exception {
        mockMvc.perform(get("/job-positions/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nouvelle fonction")))
                .andExpect(content().string(Matchers.containsString("action=\"/job-positions\"")))
                .andExpect(content().string(Matchers.containsString("Enregistrer")))
                .andExpect(content().string(Matchers.containsString("Annuler")));
    }

    @Test
    void highlightsTheJobPositionsSectionInTheMenuOfTheCreationForm() throws Exception {
        String html = mockMvc.perform(get("/job-positions/new"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuHighlights(html, "Fonctions", "Restaurants", "Collaborateurs");
    }

    @Test
    void keepsTheInputOfTheCreationFormOutOfAnyWrapperElement() throws Exception {
        String html = mockMvc.perform(get("/job-positions/new"))
                .andReturn().getResponse().getContentAsString();

        assertInputIsNotWrapped(html);
    }

    /**
     * The field of the form takes the focus, so that the user can type without clicking it
     * first.
     */
    @Test
    void focusesTheFieldOfTheCreationForm() throws Exception {
        String html = mockMvc.perform(get("/job-positions/new"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "title");
    }

    /**
     * The field of the edition form takes the focus as well, so that the user can correct the
     * title without clicking it first.
     */
    @Test
    void focusesTheFieldOfTheEditionForm() throws Exception {
        when(jobPositionService.findById(7L)).thenReturn(new JobPositionSummary(7L, "Équipier polyvalent"));

        String html = mockMvc.perform(get("/job-positions/7/edit"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "title");
    }

    @Test
    void createsAJobPosition() throws Exception {
        when(jobPositionService.create(anyString())).thenReturn(new JobPositionSummary(8L, "Cuisinier"));

        mockMvc.perform(post("/job-positions").with(csrf()).param("title", "Cuisinier"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/job-positions"));

        verify(jobPositionService).create("Cuisinier");
    }

    /**
     * The title is mandatory: the form is displayed again, with the reason of the refusal.
     */
    @Test
    void refusesToCreateAJobPositionWithoutATitle() throws Exception {
        String html = render(post("/job-positions").with(csrf()).param("title", "  "));

        assertThat(html).contains("L’intitulé de la fonction est obligatoire.");

        verify(jobPositionService, never()).create(anyString());
    }

    @Test
    void refusesToCreateAJobPositionWhoseTitleIsAlreadyTaken() throws Exception {
        when(jobPositionService.create(anyString()))
                .thenThrow(new DuplicateJobPositionTitleException("Cuisinier"));

        String html = render(post("/job-positions").with(csrf()).param("title", "Cuisinier"));

        assertThat(html).contains("Une fonction porte déjà l’intitulé");
    }

    @Test
    void rendersTheEditionFormWithTheCurrentTitle() throws Exception {
        when(jobPositionService.findById(7L)).thenReturn(new JobPositionSummary(7L, "Équipier polyvalent"));

        String html = render(get("/job-positions/7/edit"));

        assertThat(html).contains("Modifier la fonction");
        assertThat(html).contains("action=\"/job-positions/7\"");
        assertThat(html).contains("value=\"Équipier polyvalent\"");
    }

    @Test
    void keepsTheInputOfTheEditionFormOutOfAnyWrapperElement() throws Exception {
        when(jobPositionService.findById(7L)).thenReturn(new JobPositionSummary(7L, "Équipier polyvalent"));

        String html = mockMvc.perform(get("/job-positions/7/edit"))
                .andReturn().getResponse().getContentAsString();

        assertInputIsNotWrapped(html);
    }

    @Test
    void updatesAJobPosition() throws Exception {
        when(jobPositionService.update(eq(7L), anyString()))
                .thenReturn(new JobPositionSummary(7L, "Employé polyvalent"));

        mockMvc.perform(post("/job-positions/7").with(csrf()).param("title", "Employé polyvalent"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/job-positions"));

        verify(jobPositionService).update(7L, "Employé polyvalent");
    }

    @Test
    void refusesToUpdateAJobPositionWithoutATitle() throws Exception {
        String html = render(post("/job-positions/7").with(csrf()).param("title", ""));

        assertThat(html).contains("L’intitulé de la fonction est obligatoire.");

        verify(jobPositionService, never()).update(eq(7L), anyString());
    }

    @Test
    void refusesToUpdateAJobPositionToATitleAlreadyTaken() throws Exception {
        when(jobPositionService.update(eq(7L), anyString()))
                .thenThrow(new DuplicateJobPositionTitleException("Manager de Restaurant"));

        String html = render(post("/job-positions/7").with(csrf()).param("title", "Manager de Restaurant"));

        assertThat(html).contains("Une fonction porte déjà l’intitulé");
    }

    /**
     * A job position that does not exist has no screen: the client is told that the page it
     * asked for does not exist.
     */
    @Test
    void returnsNotFoundWhenTheJobPositionDoesNotExist() throws Exception {
        when(jobPositionService.findById(9999L)).thenThrow(new JobPositionNotFoundException(9999L));

        mockMvc.perform(get("/job-positions/9999/edit"))
                .andExpect(status().isNotFound());
    }

    /**
     * The error page is rendered outside of a controller, so it has no menu — but it still
     * tells the user what happened. It offers no link: the page it would link to is closed
     * to the collaborators, who reach it too.
     */
    @Test
    void rendersTheErrorPageWhenTheJobPositionDoesNotExist() throws Exception {
        when(jobPositionService.findById(9999L)).thenThrow(new JobPositionNotFoundException(9999L));

        String html = render(get("/job-positions/9999/edit"));

        assertThat(html).contains("Page introuvable");
        assertThat(html).doesNotContain("Retour aux fonctions");
    }

    /**
     * After a creation, the listing confirms it.
     */
    @Test
    void confirmsTheCreationOnTheListing() throws Exception {
        givenJobPositions("Équipier polyvalent");

        String html = render(get("/job-positions")
                .flashAttr("successMessage", "La fonction « Cuisinier » a été créée."));

        assertThat(html).contains("La fonction « Cuisinier » a été créée.");
    }

    /**
     * Asserts that the label and the input of the form are siblings: nothing may open an
     * element between them.
     *
     * @param html the rendered page
     */
    private static void assertInputIsNotWrapped(String html) {
        Matcher labelTag = Pattern.compile("<label[^>]*for=\"title\"[^>]*>.*?</label>", Pattern.DOTALL).matcher(html);
        Matcher inputTag = Pattern.compile("<input[^>]*id=\"title\"[^>]*>").matcher(html);

        assertThat(labelTag.find()).isTrue();
        assertThat(inputTag.find()).isTrue();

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
