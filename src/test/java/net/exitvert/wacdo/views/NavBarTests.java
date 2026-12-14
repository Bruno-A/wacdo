package net.exitvert.wacdo.views;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;

import net.exitvert.wacdo.models.Role;

class NavBarTests {

    private static NavBar.Section section(String label) {
        return new NavBar.Section(label, "/" + label.toLowerCase(), Set.of(Role.ADMIN));
    }

    private static NavBar navBar(String currentPath, Role role) {
        return new NavBar(currentPath, role);
    }

    @Test
    void highlightsTheSectionOfTheCurrentPage() {
        NavBar navBar = navBar("/employees", Role.ADMIN);

        assertThat(navBar.isActive(section("Employees"))).isTrue();
        assertThat(navBar.isActive(section("Restaurants"))).isFalse();
    }

    /**
     * A section stays active on its own sub-pages, so that the menu still tells where the user
     * is on the detail screen of a restaurant.
     */
    @Test
    void highlightsTheSectionOnItsSubPages() {
        NavBar navBar = navBar("/restaurants/12", Role.ADMIN);

        assertThat(navBar.isActive(section("Restaurants"))).isTrue();
        assertThat(navBar.isActive(section("Employees"))).isFalse();
    }

    @Test
    void highlightsNoSectionOnTheHomePage() {
        NavBar navBar = navBar("/", Role.ADMIN);

        assertThat(navBar.sections()).allMatch(section -> !navBar.isActive(section));
    }

    /**
     * An administrator reaches the four sections of the administration, and the screen of his
     * own assignments.
     */
    @Test
    void offersTheSectionsOfTheMenuToAnAdministrator() {
        assertThat(navBar("/", Role.ADMIN).sections())
                .extracting(NavBar.Section::label)
                .containsExactly("Restaurants", "Collaborateurs", "Fonctions", "Affectations",
                        "Mes affectations");
    }

    /**
     * A collaborator reaches the screen of his own assignments, and no section of the
     * administration: the screens are closed to them.
     */
    @Test
    void offersOnlyTheirOwnAssignmentsToACollaborator() {
        assertThat(navBar("/", Role.COLLAB).sections())
                .extracting(NavBar.Section::label)
                .containsExactly("Mes affectations");
    }

    /**
     * A manager reaches the assignments and his own ones.
     */
    @Test
    void offersTheAssignmentsToAManager() {
        assertThat(navBar("/", Role.MANAGER).sections())
                .extracting(NavBar.Section::label)
                .containsExactly("Affectations", "Mes affectations");
    }

    /**
     * The section of the assignments leads to the screen of the search of the network.
     */
    @Test
    void offersTheScreenOfTheSearchToTheSectionOfTheAssignments() {
        assertThat(navBar("/", Role.ADMIN).sections())
                .filteredOn(section -> "Affectations".equals(section.label()))
                .extracting(NavBar.Section::path)
                .containsExactly("/affectations");
    }

    /**
     * A visitor who is not connected reaches no section either.
     */
    @Test
    void offersNoSectionToAVisitor() {
        assertThat(navBar("/", null).sections()).isEmpty();
    }

    /**
     * The brand leads each role to its landing page: the home page belongs to the
     * administrators alone, so a brand that always pointed there would send a collaborator to
     * a screen closed to them.
     */
    @Test
    void leadsTheBrandToTheLandingPageOfEachRole() {
        assertThat(navBar("/", Role.ADMIN).homePath()).isEqualTo("/");
        assertThat(navBar("/", Role.MANAGER).homePath()).isEqualTo("/affectations");
        assertThat(navBar("/", Role.COLLAB).homePath()).isEqualTo("/my-assignments");
        assertThat(navBar("/", null).homePath()).isEqualTo("/");
    }
}
