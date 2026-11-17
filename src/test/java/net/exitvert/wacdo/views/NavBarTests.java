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
     * An administrator reaches the four sections of the menu.
     */
    @Test
    void offersTheFourSectionsOfTheMenuToAnAdministrator() {
        assertThat(navBar("/", Role.ADMIN).sections())
                .extracting(NavBar.Section::label)
                .containsExactly("Restaurants", "Collaborateurs", "Fonctions", "Affectations");
    }

    /**
     * A collaborator reaches no section of the administration: the screens are closed to them.
     */
    @Test
    void offersNoSectionToACollaborator() {
        assertThat(navBar("/", Role.COLLAB).sections()).isEmpty();
    }

    /**
     * A manager reaches the assignments only.
     */
    @Test
    void offersOnlyTheAssignmentsToAManager() {
        assertThat(navBar("/", Role.MANAGER).sections())
                .extracting(NavBar.Section::label)
                .containsExactly("Affectations");
    }

    /**
     * A visitor who is not connected reaches no section either.
     */
    @Test
    void offersNoSectionToAVisitor() {
        assertThat(navBar("/", null).sections()).isEmpty();
    }
}
