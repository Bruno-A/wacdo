package net.exitvert.wacdo.views;

import java.util.List;
import java.util.Set;

import net.exitvert.wacdo.models.Role;

/**
 * The main menu of the application: the sections it offers and the one currently displayed.
 *
 * <p>Like {@link FilterPanel}, it is a view helper: it holds no business rule, it only tells
 * the navigation which section of the menu is the active one, and which sections the connected
 * user may reach.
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

    /**
     * The sections of the menu, in the order of the mockup.
     *
     * <p>Each section names the roles that may reach it. The administration sections belong to
     * the administrators alone, and the assignments are also open to the managers.
     *
     * <p>The "Mes affectations" section belongs to everybody connected: the administrator is a
     * manager, and the manager is a collaborator.
     */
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
     */
    public NavBar(String currentPath, Role role) {
        this.currentPath = currentPath;
        this.role = role;
    }

    /**
     * The sections the connected user may reach, in the order of the menu.
     *
     * <p>A visitor who is not connected reaches no section: the administration screens are
     * closed to them.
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
     * <p>It is the landing page of the role, the same screen the user is sent to after logging
     * in: the home page belongs to the administrators, the search of the assignments to the
     * managers, and their own assignments to the collaborators. A brand that always pointed to
     * the home page would send a collaborator to a screen the security rules close to them.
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
     * <p>A section stays active on its own sub-pages: "/restaurants/12" still highlights
     * "Restaurants".
     *
     * @param section the section to check
     * @return {@code true} when the section is the one currently displayed
     */
    public boolean isActive(Section section) {
        return currentPath.equals(section.path()) || currentPath.startsWith(section.path() + "/");
    }
}
