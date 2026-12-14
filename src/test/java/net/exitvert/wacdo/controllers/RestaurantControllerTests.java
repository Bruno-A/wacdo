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
import net.exitvert.wacdo.services.AssignmentSummary;
import net.exitvert.wacdo.services.DuplicateRestaurantNameException;
import net.exitvert.wacdo.services.EmployeeUserDetailsService;
import net.exitvert.wacdo.services.JobPositionService;
import net.exitvert.wacdo.services.RestaurantDetail;
import net.exitvert.wacdo.services.RestaurantNotFoundException;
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
     * The team in post of the restaurant is held by the service of the assignments.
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
     * The logout button is the power icon alone, the email below it: beside the button, the
     * email took the width the menu needs, and the button ended up centred between the two
     * rows of a wrapped menu, aligned with neither.
     */
    @Test
    void offersAnIconLogoutButtonAboveTheEmail() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = mockMvc.perform(get("/restaurants"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertLogoutButtonSitsAboveTheEmail(html);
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

        assertInputIsNotWrapped(html, "name");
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

    /**
     * The acceptance criteria ask for a creation button on the listing.
     */
    @Test
    void offersACreationButtonOnTheListing() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        mockMvc.perform(get("/restaurants"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nouveau restaurant")))
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants/new\"")));
    }

    /**
     * The acceptance criteria ask for a restaurant to be clickable, to open its detail.
     */
    @Test
    void linksEveryRestaurantToItsDetail() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        mockMvc.perform(get("/restaurants"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants/1\"")));
    }

    /**
     * The listings show the same affordance to open a detail: the card is the link, it lights up
     * on hover and it carries the "Voir la fiche" label. The convention is traced, so that the
     * two listings cannot drift apart.
     */
    @Test
    void offersTheSameAffordanceAsTheListingOfTheCollaborators() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = render(get("/restaurants"));

        assertThat(html).contains("Voir la fiche →");
        assertThat(html).contains("hover:bg-wacdo-yellowLight");
        assertThat(html).contains("focus-visible:ring-4");
    }

    /**
     * The detail shows the whole identity of the restaurant: its coordinates and its technical
     * timestamps.
     */
    @Test
    void rendersTheDetailOfARestaurant() throws Exception {
        givenARestaurant();

        mockMvc.perform(get("/restaurants/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("WacDO Paris - Bastille")))
                .andExpect(content().string(Matchers.containsString("12 Rue de la Roquette")))
                .andExpect(content().string(Matchers.containsString("75011")))
                .andExpect(content().string(Matchers.containsString("Paris")))
                .andExpect(content().string(Matchers.containsString("12/01/2026 à 09:30")))
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants\"")));
    }

    /**
     * The dates and the timestamps are displayed in the French format, and never in the ISO one.
     */
    @Test
    void rendersTheDatesInTheFrenchFormat() throws Exception {
        givenARestaurant();

        mockMvc.perform(get("/restaurants/1"))
                .andExpect(status().isOk())
                // the timestamp of the row
                .andExpect(content().string(Matchers.containsString("12/01/2026 à 09:30")))
                // the start date of the assignment
                .andExpect(content().string(Matchers.containsString("01/02/2025")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("2026-01-12"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString("2025-02-01"))));
    }

    /**
     * A restaurant that does not exist has no screen: the client is told that the page it asked
     * for does not exist.
     */
    @Test
    void answersNotFoundWhenTheRestaurantDoesNotExist() throws Exception {
        when(restaurantService.findById(404L)).thenThrow(new RestaurantNotFoundException(404L));

        mockMvc.perform(get("/restaurants/404"))
                .andExpect(status().isNotFound());
    }

    /**
     * The menu highlights the section of the page being displayed, and the detail is a
     * sub-page of the restaurants.
     */
    @Test
    void highlightsTheRestaurantsSectionOnTheDetail() throws Exception {
        givenARestaurant();

        String html = mockMvc.perform(get("/restaurants/1"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuHighlights(html, "Restaurants", "Collaborateurs", "Fonctions");
    }

    /**
     * The creation form keeps its own path: the detail of a restaurant does not swallow it.
     */
    @Test
    void keepsTheCreationFormReachable() throws Exception {
        mockMvc.perform(get("/restaurants/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nouveau restaurant")));
    }

    /**
     * The acceptance criteria ask for a modification button on the detail.
     */
    @Test
    void offersTheEditionButtonOnTheDetail() throws Exception {
        givenARestaurant();

        mockMvc.perform(get("/restaurants/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Modifier")))
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants/1/edit\"")));
    }

    /**
     * The acceptance criteria ask for the fields of the restaurant to be edited, and for them to
     * be validated.
     */
    @Test
    void rendersTheEditionFormWithTheValuesOfTheRestaurant() throws Exception {
        givenARestaurant();

        String html = render(get("/restaurants/1/edit"));

        assertThat(html).contains("Modifier le restaurant");
        assertThat(html).contains("value=\"WacDO Paris - Bastille\"");
        assertThat(html).contains("value=\"12 Rue de la Roquette\"");
        assertThat(html).contains("value=\"75011\"");
        assertThat(html).contains("value=\"Paris\"");
        assertThat(html).contains("action=\"/restaurants/1\"");
    }

    @Test
    void updatesARestaurant() throws Exception {
        when(restaurantService.update(eq(1L), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(new RestaurantSummary(1L, "WacDO Lyon - Presqu'Île", "4 Place Bellecour", "69002", "Lyon"));

        mockMvc.perform(post("/restaurants/1").with(csrf())
                        .param("name", "WacDO Lyon - Presqu'Île")
                        .param("address", "4 Place Bellecour")
                        .param("postalCode", "69002")
                        .param("city", "Lyon"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/restaurants/1"))
                .andExpect(result -> assertThat(result.getFlashMap().get("successMessage")).asString()
                        .contains("WacDO Lyon - Presqu'Île"));

        verify(restaurantService).update(1L, "WacDO Lyon - Presqu'Île", "4 Place Bellecour", "69002", "Lyon");
    }

    /**
     * The name of a restaurant is unique: the form is displayed again, with the reason of the
     * refusal.
     */
    @Test
    void refusesToUpdateARestaurantWhoseNameIsAlreadyTaken() throws Exception {
        when(restaurantService.update(any(), any(), any(), any(), any()))
                .thenThrow(new DuplicateRestaurantNameException("WacDO Lyon - Presqu'Île"));

        String html = render(post("/restaurants/1").with(csrf())
                .param("name", "WacDO Lyon - Presqu'Île")
                .param("address", "4 Place Bellecour")
                .param("postalCode", "69002")
                .param("city", "Lyon"));

        assertThat(html).contains("Un restaurant porte déjà le nom");
    }

    /**
     * The fields of the restaurant are mandatory: the form is displayed again, with the reason
     * of the refusal.
     */
    @Test
    void refusesToUpdateARestaurantWithoutAMandatoryField() throws Exception {
        String html = render(post("/restaurants/1").with(csrf())
                .param("name", "  ")
                .param("address", "4 Place Bellecour")
                .param("postalCode", "69002")
                .param("city", "Lyon"));

        assertThat(html).contains("Le nom du restaurant est obligatoire.");

        verify(restaurantService, never()).update(any(), any(), any(), any(), any());
    }

    /**
     * A restaurant that does not exist has no screen to edit.
     */
    @Test
    void answersNotFoundWhenTheRestaurantToEditDoesNotExist() throws Exception {
        when(restaurantService.findById(404L)).thenThrow(new RestaurantNotFoundException(404L));

        mockMvc.perform(get("/restaurants/404/edit"))
                .andExpect(status().isNotFound());
    }

    private void givenARestaurant() {
        RestaurantDetail detail = new RestaurantDetail(1L, "WacDO Paris - Bastille", "12 Rue de la Roquette",
                "75011", "Paris", LocalDateTime.of(2026, 1, 12, 9, 30), LocalDateTime.of(2026, 1, 12, 9, 30));
        when(restaurantService.findById(1L)).thenReturn(detail);

        AssignmentSummary assignment = new AssignmentSummary(10L, 2L, "LAITUE", "Alice", "Équipier polyvalent",
                LocalDate.of(2025, 2, 1), null, AssignmentState.ONGOING);
        when(assignmentService.findActiveTeam(eq(1L), any(), any(), any(), anyInt()))
                .thenReturn(new PageImpl<>(List.of(assignment), PageRequest.of(0, 10), 1));
    }

    /**
     * The acceptance criteria ask for the collaborators in post of the restaurant.
     */
    @Test
    void rendersTheTeamInPostOfTheRestaurant() throws Exception {
        givenARestaurant();

        mockMvc.perform(get("/restaurants/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("LAITUE Alice")))
                .andExpect(content().string(Matchers.containsString("Équipier polyvalent")))
                .andExpect(content().string(Matchers.containsString("01/02/2025")))
                .andExpect(content().string(Matchers.containsString("1 collaborateur(s) en poste")));
    }

    /**
     * An assignment that ends in the future holds the collaborator until that day: the team shows
     * the whole period, and not only the day he joined the restaurant.
     */
    @Test
    void showsThePeriodOfAnAssignmentThatEndsInTheFuture() throws Exception {
        givenARestaurant();

        AssignmentSummary bounded = new AssignmentSummary(10L, 2L, "LAITUE", "Alice", "Équipier polyvalent",
                LocalDate.of(2025, 2, 1), LocalDate.of(2027, 1, 26), AssignmentState.ONGOING);
        when(assignmentService.findActiveTeam(eq(1L), any(), any(), any(), anyInt()))
                .thenReturn(new PageImpl<>(List.of(bounded), PageRequest.of(0, 10), 1));

        String html = mockMvc.perform(get("/restaurants/1"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("01/02/2025").contains("26/01/2027");
    }

    /**
     * A collaborator who is coming is shown as such: the assignment has not started yet.
     */
    @Test
    void showsTheCollaboratorsWhoAreComing() throws Exception {
        givenARestaurant();

        AssignmentSummary planned = new AssignmentSummary(11L, 3L, "VACQUIN", "Sylvie", "Responsable de Quart",
                LocalDate.of(2027, 2, 27), null, AssignmentState.PLANNED);
        when(assignmentService.findActiveTeam(eq(1L), any(), any(), any(), anyInt()))
                .thenReturn(new PageImpl<>(List.of(planned), PageRequest.of(0, 10), 1));

        String html = mockMvc.perform(get("/restaurants/1"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("à partir du").contains("27/02/2027");
    }

    /**
     * The acceptance criteria ask for the assignment to be created from the restaurant: the
     * detail offers the button that opens the form.
     */
    @Test
    void offersTheAssignmentButtonOnTheDetail() throws Exception {
        givenARestaurant();

        mockMvc.perform(get("/restaurants/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Affecter un collaborateur")))
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants/1/assignments/new\"")));
    }

    /**
     * The team is filtered by job position, by collaborator name and by start date.
     */
    @Test
    void offersTheFiltersOfTheTeam() throws Exception {
        givenARestaurant();

        String html = mockMvc.perform(get("/restaurants/1").param("employeeName", "Laitue")
                .param("jobPosition", "Équipier polyvalent"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("Réinitialiser le filtre Collaborateur");
        assertThat(html).doesNotContain("Réinitialiser le filtre Depuis le");
    }

    /**
     * The criterion of the function is a choice among the functions: the panel offers them in a
     * list, and the one that is applied is the one that is selected.
     */
    @Test
    void offersTheFunctionsOfTheTeamInAList() throws Exception {
        givenARestaurant();
        when(jobPositionService.findAllTitles())
                .thenReturn(List.of("Équipier polyvalent", "Manager de Restaurant", "Responsable de Quart"));

        String html = render(get("/restaurants/1").param("jobPosition", "Manager de Restaurant"));

        assertThat(html).containsPattern("<select id=\"jobPosition\"");
        assertThat(html).containsPattern("<option value=\"Équipier polyvalent\"");
        assertThat(html).containsPattern("<option value=\"Manager de Restaurant\"[^>]*selected=\"selected\"");
        assertThat(html).doesNotContainPattern("<option value=\"Équipier polyvalent\"[^>]*selected");
    }

    /**
     * The first option of the list drops the criterion: the team holds every function again.
     */
    @Test
    void offersTheChoiceThatDropsTheCriterionOfTheFunction() throws Exception {
        givenARestaurant();
        when(jobPositionService.findAllTitles()).thenReturn(List.of("Équipier polyvalent"));

        String html = render(get("/restaurants/1"));

        assertThat(html).containsPattern("<option value=\"\">— Toutes les fonctions —</option>");
    }

    /**
     * Dropping one criterion of the team keeps the other ones.
     */
    /**
     * Dropping one criterion of the team keeps the other ones.
     *
     * <p>The criterion of the function is a choice among the functions: it is dropped by the first
     * option of the list, and not by a link of its own. The global reset drops every criterion.
     */
    @Test
    void theResetLinkOfTheTeamDropsOnlyThatCriterion() throws Exception {
        givenARestaurant();

        mockMvc.perform(get("/restaurants/1").param("employeeName", "Laitue")
                        .param("jobPosition", "Équipier polyvalent"))
                .andExpect(status().isOk())
                // dropping "employeeName" keeps the job position
                .andExpect(content().string(
                        Matchers.containsString("href=\"/restaurants/1?jobPosition=%C3%89quipier%20polyvalent\"")))
                // the global reset drops every criterion
                .andExpect(content().string(
                        Matchers.containsString("href=\"/restaurants/1\"")));
    }

    /**
     * The first field of the panel takes the focus, so that the user can type without clicking
     * the field first.
     */
    @Test
    void focusesTheFirstFieldOfTheTeamPanel() throws Exception {
        givenARestaurant();

        String html = mockMvc.perform(get("/restaurants/1"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "employeeName");
        FormAssertions.assertFieldIsNotFocused(html, "jobPosition");
        FormAssertions.assertFieldIsNotFocused(html, "startDate");
    }

    @Test
    void rendersTheCreationForm() throws Exception {
        mockMvc.perform(get("/restaurants/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nouveau restaurant")))
                .andExpect(content().string(Matchers.containsString("action=\"/restaurants\"")))
                .andExpect(content().string(Matchers.containsString("Enregistrer")))
                .andExpect(content().string(Matchers.containsString("Annuler")));
    }

    /**
     * The first field of the form takes the focus, so that the user can type without clicking
     * the field first. The other fields do not.
     */
    @Test
    void focusesTheFirstFieldOfTheCreationForm() throws Exception {
        String html = mockMvc.perform(get("/restaurants/new"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "name");
        FormAssertions.assertFieldIsNotFocused(html, "address");
        FormAssertions.assertFieldIsNotFocused(html, "postalCode");
        FormAssertions.assertFieldIsNotFocused(html, "city");
    }

    @Test
    void keepsTheInputOfTheCreationFormOutOfAnyWrapperElement() throws Exception {
        String html = mockMvc.perform(get("/restaurants/new"))
                .andReturn().getResponse().getContentAsString();

        assertInputIsNotWrapped(html, "name");
        assertInputIsNotWrapped(html, "address");
        assertInputIsNotWrapped(html, "postalCode");
        assertInputIsNotWrapped(html, "city");
    }

    @Test
    void createsARestaurant() throws Exception {
        when(restaurantService.create(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(new RestaurantSummary(9L, "WacDO Lyon - Presqu'Île", "4 Place Bellecour", "69002", "Lyon"));

        mockMvc.perform(post("/restaurants").with(csrf())
                        .param("name", "WacDO Lyon - Presqu'Île")
                        .param("address", "4 Place Bellecour")
                        .param("postalCode", "69002")
                        .param("city", "Lyon"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/restaurants"));

        verify(restaurantService).create("WacDO Lyon - Presqu'Île", "4 Place Bellecour", "69002", "Lyon");
    }

    /**
     * The name, the address, the postal code and the city are mandatory: the form is displayed
     * again, with the reason of the refusal.
     */
    @Test
    void refusesToCreateARestaurantWithoutAMandatoryField() throws Exception {
        String html = render(post("/restaurants").with(csrf())
                .param("name", "  ")
                .param("address", "4 Place Bellecour")
                .param("postalCode", "69002")
                .param("city", "Lyon"));

        assertThat(html).contains("Le nom du restaurant est obligatoire.");

        verify(restaurantService, never()).create(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void refusesToCreateARestaurantWhoseNameIsAlreadyTaken() throws Exception {
        when(restaurantService.create(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new DuplicateRestaurantNameException("WacDO Lyon - Presqu'Île"));

        String html = render(post("/restaurants").with(csrf())
                .param("name", "WacDO Lyon - Presqu'Île")
                .param("address", "4 Place Bellecour")
                .param("postalCode", "69002")
                .param("city", "Lyon"));

        assertThat(html).contains("Un restaurant porte déjà le nom");
    }

    /**
     * After a creation, the listing confirms it.
     */
    @Test
    void confirmsTheCreationOnTheListing() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = render(get("/restaurants")
                .flashAttr("successMessage", "Le restaurant « WacDO Lyon - Presqu'Île » a été créé."));

        assertThat(html).contains("Le restaurant « WacDO Lyon - Presqu'Île » a été créé.");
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
