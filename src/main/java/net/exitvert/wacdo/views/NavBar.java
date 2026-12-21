package net.exitvert.wacdo.views;

import java.util.List;
import java.util.Set;

import net.exitvert.wacdo.models.Role;

/**
 * The main menu of the application: the sections it offers and the one currently displayed.
 */
public class NavBar {

    /**
     * A section of the main menu.
     *
     * @param label     the label of the section, as the user reads it
     * @param path      the path of the screen of the section
     * @param visibleTo the roles that may reach the section
     */
    public record Section(String label, String path, Set<Role> visibleTo) {
    }

    private static final List<Section> SECTIONS = List.of(
            new Section("Restaurants", "/restaurants", Set.of(Role.ADMIN)),
            new Section("Collaborateurs", "/employees", Set.of(Role.ADMIN)),
            new Section("Fonctions", "/job-positions", Set.of(Role.ADMIN)),
            new Section("Affectations", "/affectations", Set.of(Role.ADMIN, Role.MANAGER)),
            new Section("Mes affectations", "/my-assignments", Set.of(Role.ADMIN, Role.MANAGER, Role.COLLAB)));

    private final String currentPath;
    private final Role role;

    /**
     * @param currentPath the path of the page being displayed, without its query string
     * @param role        the role of the connected user, {@code null} when nobody is connected
     *
     */
    public NavBar(String currentPath, Role role) {
        this.currentPath = currentPath;
        this.role = role;
    }

    /**
     * The sections the connected user may reach, in the order of the menu.
     *
     * @return the sections the connected user may reach
     */
    public List<Section> sections() {
        if (role == null) {
            return List.of();
        }

        return SECTIONS.stream()
                .filter(section -> section.visibleTo().contains(role))
                .toList();
    }

    /**
     * The screen the brand of the banner leads to, for the role of the connected user.
     *
     * @return the path of the screen of the brand
     */
    public String homePath() {
        if (role == null) {
            return "/";
        }

        return switch (role) {
            case ADMIN -> "/";
            case MANAGER -> "/affectations";
            case COLLAB -> "/my-assignments";
        };
    }

    /**
     * Whether the given section is the one currently displayed.
     *
     * @param section the section to check
     * @return {@code true} when the section is the one currently displayed
     */
    public boolean isActive(Section section) {
        return currentPath.equals(section.path()) || currentPath.startsWith(section.path() + "/");
    }
}
