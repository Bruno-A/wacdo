package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Assertions on the main menu, which every screen renders through the layout fragment.
 */
final class MenuAssertions {

    private MenuAssertions() {
    }

    /**
     * Asserts that the menu highlights the given section, and only it.
     *
     * @param html       the rendered page
     * @param highlighted the label of the section of the current page
     * @param others     the labels of the other sections
     */
    static void assertMenuHighlights(String html, String highlighted, String... others) {
        assertThat(menuLink(html, highlighted)).contains("bg-wacdo-yellow");

        for (String other : others) {
            assertThat(menuLink(html, other)).contains("bg-white").doesNotContain("bg-wacdo-yellow");
        }
    }

    /** Asserts that the menu highlights no section at all, as on the home page. */
    static void assertMenuHighlightsNothing(String html) {
        for (String label : new String[] { "Restaurants", "Collaborateurs", "Fonctions" }) {
            assertThat(menuLink(html, label)).contains("bg-white").doesNotContain("bg-wacdo-yellow");
        }
    }

    /**
     * Asserts that the menu does not offer the given section.
     *
     * <p>The administration sections are closed to the collaborators and to the managers: the
     * menu must not offer what the authorisation rules refuse.
     */
    static void assertMenuDoesNotOffer(String html, String label) {
        Matcher matcher = Pattern.compile("<a[^>]*>" + label + "</a>", Pattern.DOTALL).matcher(html);

        assertThat(matcher.find()).isFalse();
    }

    /** The opening tag of the menu link carrying the given label. */
    private static String menuLink(String html, String label) {
        Matcher matcher = Pattern.compile("<a[^>]*>" + label + "</a>", Pattern.DOTALL).matcher(html);
        assertThat(matcher.find()).isTrue();
        return matcher.group();
    }
}
