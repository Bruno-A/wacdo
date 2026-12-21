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

    @Test
    void offersTheSectionsOfTheMenuToAnAdministrator() {
        assertThat(navBar("/", Role.ADMIN).sections())
                .extracting(NavBar.Section::label)
                .containsExactly("Restaurants", "Collaborateurs", "Fonctions", "Affectations",
                        "Mes affectations");
    }

    @Test
    void offersOnlyTheirOwnAssignmentsToACollaborator() {
        assertThat(navBar("/", Role.COLLAB).sections())
                .extracting(NavBar.Section::label)
                .containsExactly("Mes affectations");
    }

    @Test
    void offersTheAssignmentsToAManager() {
        assertThat(navBar("/", Role.MANAGER).sections())
                .extracting(NavBar.Section::label)
                .containsExactly("Affectations", "Mes affectations");
    }

    @Test
    void offersTheScreenOfTheSearchToTheSectionOfTheAssignments() {
        assertThat(navBar("/", Role.ADMIN).sections())
                .filteredOn(section -> "Affectations".equals(section.label()))
                .extracting(NavBar.Section::path)
                .containsExactly("/affectations");
    }

    @Test
    void offersNoSectionToAVisitor() {
        assertThat(navBar("/", null).sections()).isEmpty();
    }

    @Test
    void leadsTheBrandToTheLandingPageOfEachRole() {
        assertThat(navBar("/", Role.ADMIN).homePath()).isEqualTo("/");
        assertThat(navBar("/", Role.MANAGER).homePath()).isEqualTo("/affectations");
        assertThat(navBar("/", Role.COLLAB).homePath()).isEqualTo("/my-assignments");
        assertThat(navBar("/", null).homePath()).isEqualTo("/");
    }
}
