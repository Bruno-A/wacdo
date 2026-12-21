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

    @MockitoBean
    private EmployeeUserDetailsService employeeUserDetailsService;

    @Test
    void rendersTheHomePage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Interface Interne RH")));
    }

    @Test
    void highlightsNoSectionInTheMenu() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        MenuAssertions.assertMenuHighlightsNothing(html);
    }

    @Test
    void displaysTheLogoInTheBannerAndInTheFooter() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html.split("src=\"/logo.svg\"", -1)).hasSize(3);
    }

    @Test
    void offersTheEntryPointsOfTheListings() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("href=\"/restaurants\"")))
                .andExpect(content().string(Matchers.containsString("href=\"/employees\"")))
                .andExpect(content().string(Matchers.containsString("href=\"/job-positions\"")));
    }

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

    @Test
    void leadsTheBrandToTheHomePageForAnAdministrator() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("<a href=\"/\" class=\"flex items-center gap-3 group shrink-0\">");
    }

    @Test
    @WithMockUser(roles = "COLLAB")
    void leadsTheBrandToTheirOwnAssignmentsForACollaborator() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("<a href=\"/my-assignments\" class=\"flex items-center gap-3 group shrink-0\">")
                .doesNotContain("<a href=\"/\" class=\"flex items-center gap-3 group shrink-0\">");
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void leadsTheBrandToTheSearchOfTheAssignmentsForAManager() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andReturn().getResponse().getContentAsString();

        assertThat(html).contains("<a href=\"/affectations\" class=\"flex items-center gap-3 group shrink-0\">")
                .doesNotContain("<a href=\"/\" class=\"flex items-center gap-3 group shrink-0\">");
    }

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
