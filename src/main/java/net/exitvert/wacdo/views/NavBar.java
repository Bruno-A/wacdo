package net.exitvert.wacdo.views;

import java.util.List;

/**
 * The main menu of the application: the sections it offers and the one currently displayed.
 *
 * <p>Like {@link FilterPanel}, it is a view helper: it holds no business rule, it only tells
 * the navigation which section of the menu is the active one.
 */
public class NavBar {

    /** A section of the main menu. */
    public record Section(String label, String path) {
    }

    /**
     * The sections of the menu, in the order of the mockup.
     *
     * <p>The "Affectations" section is not implemented yet: its path is a placeholder until
     * story 16 gives it a screen.
     */
    private static final List<Section> SECTIONS = List.of(
            new Section("Restaurants", "/restaurants"),
            new Section("Collaborateurs", "/employees"),
            new Section("Fonctions", "/job-positions"),
            new Section("Affectations", "#"));

    private final String currentPath;

    /**
     * @param currentPath the path of the page being displayed, without its query string
     */
    public NavBar(String currentPath) {
        this.currentPath = currentPath;
    }

    /** The sections of the menu. */
    public List<Section> sections() {
        return SECTIONS;
    }

    /**
     * Whether the given section is the one currently displayed.
     *
     * <p>A section stays active on its own sub-pages: "/restaurants/12" still highlights
     * "Restaurants".
     */
    public boolean isActive(Section section) {
        return currentPath.equals(section.path()) || currentPath.startsWith(section.path() + "/");
    }
}
