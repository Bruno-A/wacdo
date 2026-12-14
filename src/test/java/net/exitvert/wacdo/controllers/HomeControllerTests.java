package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import net.exitvert.wacdo.services.EmployeeUserDetailsService;

@WebMvcTest(HomeController.class)
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class HomeControllerTests {

    @Autowired
    private MockMvc mockMvc;

    /**
     * The collaborators are read from the database to authenticate them. The test does not
     * log anybody in, but the real service replaces the in-memory user Spring Boot would
     * create otherwise.
     */
    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    @Test
    void rendersTheHomePage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Interface Interne RH")));
    }

    /**
     * The home page is not a section of the menu, so the menu highlights nothing there.
     */
    @Test
    void highlightsNoSectionInTheMenu() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuHighlightsNothing(html);
    }

    /**
     * The banner and the footer both display the mark of the application, and it is the very
     * drawing of the icon of the tab: the logo is declared once, in the layout fragment.
     */
    @Test
    void displaysTheLogoInTheBannerAndInTheFooter() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html.split("src=\"/logo.svg\"", -1)).hasSize(3);
    }

    /**
     * The home page offers the entry points of the implemented listings: the restaurants, the
     * collaborators and the job positions.
     */
    @Test
    void offersTheEntryPointsOfTheListings() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants\"")))
                .andExpect(content().string(Matchers.containsString("href=\"/employees\"")))
                .andExpect(content().string(Matchers.containsString("href=\"/job-positions\"")));
    }

    /**
     * The administration sections are closed to a collaborator: the menu must not offer what
     * the authorisation rules refuse.
     */
    @Test
    @WithMockUser(roles = "COLLAB")
    void hidesTheAdministrationSectionsFromACollaborator() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuDoesNotOffer(html, "Restaurants");
        MenuAssertions.assertMenuDoesNotOffer(html, "Collaborateurs");
        MenuAssertions.assertMenuDoesNotOffer(html, "Fonctions");
        MenuAssertions.assertMenuDoesNotOffer(html, "Affectations");
    }

    /**
     * The brand of the banner leads to the home page for an administrator, whose landing page
     * it is.
     */
    @Test
    void leadsTheBrandToTheHomePageForAnAdministrator() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("<a href=\"/\" class=\"flex items-center gap-3 group shrink-0\">");
    }

    /**
     * The brand of the banner leads a collaborator to their own assignments, not to the home
     * page closed to them by the security rules.
     */
    @Test
    @WithMockUser(roles = "COLLAB")
    void leadsTheBrandToTheirOwnAssignmentsForACollaborator() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("<a href=\"/my-assignments\" class=\"flex items-center gap-3 group shrink-0\">")
                .doesNotContain("<a href=\"/\" class=\"flex items-center gap-3 group shrink-0\">");
    }

    /**
     * The brand of the banner leads a manager to the search of the assignments of the network,
     * their landing page.
     */
    @Test
    @WithMockUser(roles = "MANAGER")
    void leadsTheBrandToTheSearchOfTheAssignmentsForAManager() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("<a href=\"/affectations\" class=\"flex items-center gap-3 group shrink-0\">")
                .doesNotContain("<a href=\"/\" class=\"flex items-center gap-3 group shrink-0\">");
    }

    /**
     * A manager reaches the assignments only: the other sections belong to the
     * administrators.
     */
    @Test
    @WithMockUser(roles = "MANAGER")
    void offersOnlyTheAssignmentsToAManager() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuDoesNotOffer(html, "Restaurants");
        MenuAssertions.assertMenuDoesNotOffer(html, "Collaborateurs");
        MenuAssertions.assertMenuDoesNotOffer(html, "Fonctions");
        assertThat(html).contains("Affectations");
    }
}
