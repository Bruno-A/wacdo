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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import net.exitvert.wacdo.services.EmployeeUserDetailsService;
import net.exitvert.wacdo.services.RestaurantService;
import net.exitvert.wacdo.services.RestaurantSummary;

@WebMvcTest(RestaurantController.class)
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class RestaurantControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RestaurantService restaurantService;

    /**
     * The collaborators are read from the database to authenticate them. The test does not
     * log anybody in, but the real service replaces the in-memory user Spring Boot would
     * create otherwise.
     */
    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    private void givenRestaurants(String... names) {
        List<RestaurantSummary> restaurants = List.of(names).stream()
                .map(name -> new RestaurantSummary(1L, name, "12 Rue de la Roquette", "75011", "Paris"))
                .toList();
        when(restaurantService.search(any(), any(), any(), anyInt()))
                .thenReturn(new PageImpl<>(restaurants, PageRequest.of(0, 10), 3));
    }

    @Test
    void rendersTheListWithoutAnyResetLinkWhenNoCriterionIsApplied() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        mockMvc.perform(get("/restaurants"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("WacDO Paris - Bastille")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Réinitialiser le filtre"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString(">Réinitialiser<"))));
    }

    @Test
    void offersAResetLinkOnEachAppliedCriterion() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        mockMvc.perform(get("/restaurants").param("name", "Bastille").param("city", "Paris"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Réinitialiser le filtre Nom")))
                .andExpect(content().string(Matchers.containsString("Réinitialiser le filtre Ville")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Réinitialiser le filtre Code postal"))));
    }

    @Test
    void theResetLinkOfACriterionDropsOnlyThatCriterion() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        mockMvc.perform(get("/restaurants").param("name", "Bastille").param("postalCode", "75011").param("city", "Paris"))
                .andExpect(status().isOk())
                // dropping "name" keeps the postal code and the city
                .andExpect(content().string(
                        Matchers.containsString("href=\"/restaurants?postalCode=75011&amp;city=Paris\"")))
                // dropping "postalCode" keeps the name and the city
                .andExpect(content().string(
                        Matchers.containsString("href=\"/restaurants?name=Bastille&amp;city=Paris\"")))
                // dropping "city" keeps the name and the postal code
                .andExpect(content().string(
                        Matchers.containsString("href=\"/restaurants?name=Bastille&amp;postalCode=75011\"")));
    }

    @Test
    void offersAGlobalResetWhenACriterionIsApplied() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        mockMvc.perform(get("/restaurants").param("name", "Bastille"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants\"")))
                .andExpect(content().string(Matchers.containsString("Réinitialiser")));
    }

    @Test
    void doesNotFailOnANegativePageNumber() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        mockMvc.perform(get("/restaurants").param("page", "-1"))
                .andExpect(status().isOk());
    }

    /**
     * The menu highlights the section of the page being displayed, so that the user always
     * knows where he is.
     */
    @Test
    void highlightsTheRestaurantsSectionInTheMenu() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = mockMvc.perform(get("/restaurants"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuHighlights(html, "Restaurants", "Collaborateurs", "Fonctions");
    }

    /**
     * The input must not be nested inside another element: an input wrapped in a div loses its
     * "textbox" role in the accessibility tree, and screen readers stop announcing it as a field.
     * The label, the input and the reset link must therefore be siblings.
     */
    @Test
    void keepsTheInputOutOfAnyWrapperElement() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = mockMvc.perform(get("/restaurants").param("name", "Bastille"))
                .andReturn().getResponse().getContentAsString();

        Matcher labelTag = Pattern.compile("<label[^>]*for=\"name\"[^>]*>.*?</label>", Pattern.DOTALL).matcher(html);
        Matcher inputTag = Pattern.compile("<input[^>]*id=\"name\"[^>]*>").matcher(html);

        assertThat(labelTag.find()).isTrue();
        assertThat(inputTag.find()).isTrue();

        // Nothing may open an element between the label and the input.
        String between = html.substring(labelTag.end(), inputTag.start());
        assertThat(between).doesNotContain("<");
    }

    /**
     * The first field of the form takes the focus, so that the user can type without clicking
     * the field first. The other fields do not.
     */
    @Test
    void focusesTheFirstFieldOfTheFilterPanel() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = mockMvc.perform(get("/restaurants"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "name");
        FormAssertions.assertFieldIsNotFocused(html, "postalCode");
        FormAssertions.assertFieldIsNotFocused(html, "city");
    }
}
