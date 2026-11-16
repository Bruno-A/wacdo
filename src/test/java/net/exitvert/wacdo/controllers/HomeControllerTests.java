package net.exitvert.wacdo.controllers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HomeController.class)
@AutoConfigureMockMvc
class HomeControllerTests {

    @Autowired
    MockMvc mockMvc;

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
}
