package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.JobPositionSummary;

@WebMvcTest(JobPositionController.class)
@AutoConfigureMockMvc
class JobPositionControllerTests {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    JobPositionService jobPositionService;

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

        Matcher labelTag = Pattern.compile("<label[^>]*for=\"title\"[^>]*>.*?</label>", Pattern.DOTALL).matcher(html);
        Matcher inputTag = Pattern.compile("<input[^>]*id=\"title\"[^>]*>").matcher(html);

        assertThat(labelTag.find()).isTrue();
        assertThat(inputTag.find()).isTrue();

        // Nothing may open an element between the label and the input.
        String between = html.substring(labelTag.end(), inputTag.start());
        assertThat(between).doesNotContain("<");
    }
}
