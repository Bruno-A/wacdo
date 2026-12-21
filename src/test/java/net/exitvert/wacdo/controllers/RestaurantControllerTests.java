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

    @MockitoBean
    private AssignmentService assignmentService;

    @MockitoBean
    private JobPositionService jobPositionService;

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

    @Test
    void highlightsTheRestaurantsSectionInTheMenu() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = mockMvc.perform(get("/restaurants"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuHighlights(html, "Restaurants", "Collaborateurs", "Fonctions");
    }

    @Test
    void offersAnIconLogoutButtonAboveTheEmail() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = mockMvc.perform(get("/restaurants"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertLogoutButtonSitsAboveTheEmail(html);
    }

    @Test
    void keepsTheInputOutOfAnyWrapperElement() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = mockMvc.perform(get("/restaurants").param("name", "Bastille"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsNotWrapped(html, "name");
    }

    @Test
    void focusesTheFirstFieldOfTheFilterPanel() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = mockMvc.perform(get("/restaurants"))
                .andReturn().getResponse().getContentAsString();

        FormAssertions.assertFieldIsFocused(html, "name");
        FormAssertions.assertFieldIsNotFocused(html, "postalCode");
        FormAssertions.assertFieldIsNotFocused(html, "city");
    }

    @Test
    void offersACreationButtonOnTheListing() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        mockMvc.perform(get("/restaurants"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nouveau restaurant")))
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants/new\"")));
    }

    @Test
    void linksEveryRestaurantToItsDetail() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        mockMvc.perform(get("/restaurants"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants/1\"")));
    }

    @Test
    void offersTheSameAffordanceAsTheListingOfTheCollaborators() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = render(get("/restaurants"));

        assertThat(html).contains("Voir la fiche →");
        assertThat(html).contains("hover:bg-wacdo-yellowLight");
        assertThat(html).contains("focus-visible:ring-4");
    }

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

    @Test
    void answersNotFoundWhenTheRestaurantDoesNotExist() throws Exception {
        when(restaurantService.findById(404L)).thenThrow(new RestaurantNotFoundException(404L));

        mockMvc.perform(get("/restaurants/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void highlightsTheRestaurantsSectionOnTheDetail() throws Exception {
        givenARestaurant();

        String html = mockMvc.perform(get("/restaurants/1"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuHighlights(html, "Restaurants", "Collaborateurs", "Fonctions");
    }

    @Test
    void keepsTheCreationFormReachable() throws Exception {
        mockMvc.perform(get("/restaurants/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nouveau restaurant")));
    }

    @Test
    void offersTheEditionButtonOnTheDetail() throws Exception {
        givenARestaurant();

        mockMvc.perform(get("/restaurants/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Modifier")))
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants/1/edit\"")));
    }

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

    @Test
    void offersTheAssignmentButtonOnTheDetail() throws Exception {
        givenARestaurant();

        mockMvc.perform(get("/restaurants/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Affecter un collaborateur")))
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants/1/assignments/new\"")));
    }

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

    @Test
    void offersTheChoiceThatDropsTheCriterionOfTheFunction() throws Exception {
        givenARestaurant();
        when(jobPositionService.findAllTitles()).thenReturn(List.of("Équipier polyvalent"));

        String html = render(get("/restaurants/1"));

        assertThat(html).containsPattern("<option value=\"\">— Toutes les fonctions —</option>");
    }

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

        FormAssertions.assertFieldIsNotWrapped(html, "name");
        FormAssertions.assertFieldIsNotWrapped(html, "address");
        FormAssertions.assertFieldIsNotWrapped(html, "postalCode");
        FormAssertions.assertFieldIsNotWrapped(html, "city");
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

    @Test
    void confirmsTheCreationOnTheListing() throws Exception {
        givenRestaurants("WacDO Paris - Bastille");

        String html = render(get("/restaurants")
                .flashAttr("successMessage", "Le restaurant « WacDO Lyon - Presqu'Île » a été créé."));

        assertThat(html).contains("Le restaurant « WacDO Lyon - Presqu'Île » a été créé.");
    }

    private String render(MockHttpServletRequestBuilder request) throws Exception {
        return HtmlUtils.htmlUnescape(mockMvc.perform(request)
                .andReturn().getResponse().getContentAsString());
    }
}
