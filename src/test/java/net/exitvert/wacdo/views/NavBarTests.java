package net.exitvert.wacdo.views;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NavBarTests {

    private static NavBar.Section section(String label) {
        return new NavBar.Section(label, "/" + label.toLowerCase());
    }

    @Test
    void highlightsTheSectionOfTheCurrentPage() {
        NavBar navBar = new NavBar("/employees");

        assertThat(navBar.isActive(section("Employees"))).isTrue();
        assertThat(navBar.isActive(section("Restaurants"))).isFalse();
    }

    /**
     * A section stays active on its own sub-pages, so that the menu still tells where the user
     * is on the detail screen of a restaurant.
     */
    @Test
    void highlightsTheSectionOnItsSubPages() {
        NavBar navBar = new NavBar("/restaurants/12");

        assertThat(navBar.isActive(section("Restaurants"))).isTrue();
        assertThat(navBar.isActive(section("Employees"))).isFalse();
    }

    @Test
    void highlightsNoSectionOnTheHomePage() {
        NavBar navBar = new NavBar("/");

        assertThat(navBar.sections()).allMatch(section -> !navBar.isActive(section));
    }

    @Test
    void offersTheFourSectionsOfTheMenu() {
        assertThat(new NavBar("/").sections())
                .extracting(NavBar.Section::label)
                .containsExactly("Restaurants", "Collaborateurs", "Fonctions", "Affectations");
    }
}
