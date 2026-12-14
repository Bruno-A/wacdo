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
    public static void assertMenuHighlights(String html, String highlighted, String... others) {
        assertThat(menuLink(html, highlighted)).contains("bg-wacdo-yellow");

        for (String other : others) {
            assertThat(menuLink(html, other)).contains("bg-white").doesNotContain("bg-wacdo-yellow");
        }
    }

    /**
     * Asserts that the menu highlights no section at all, as on the home page.
     *
     * @param html the rendered page
     */
    public static void assertMenuHighlightsNothing(String html) {
        for (String label : new String[] { "Restaurants", "Collaborateurs", "Fonctions" }) {
            assertThat(menuLink(html, label)).contains("bg-white").doesNotContain("bg-wacdo-yellow");
        }
    }

    /**
     * Asserts that the menu does not offer the given section.
     *
     * <p>The administration sections are closed to the collaborators and to the managers: the
     * menu must not offer what the authorisation rules refuse.
     *
     * @param html  the rendered page
     * @param label the label of the section
     */
    public static void assertMenuDoesNotOffer(String html, String label) {
        Matcher matcher = Pattern.compile("<a[^>]*>" + label + "</a>", Pattern.DOTALL).matcher(html);

        assertThat(matcher.find()).isFalse();
    }

    /**
     * Asserts that the logout button is the power icon alone, with the email below it.
     *
     * <p>Beside the button, the email took the width the menu needs; on a narrow screen the
     * menu wraps on two rows and a button centred between them aligns with neither row. The
     * label of the icon button is carried by its {@code title} and by a visually hidden text,
     * so that screen readers announce it too.
     *
     * @param html the rendered page
     */
    public static void assertLogoutButtonSitsAboveTheEmail(String html) {
        assertThat(html).contains("title=\"Déconnexion\"");
        assertThat(html).contains("<span class=\"sr-only\">Déconnexion</span>");

        Matcher matcher = Pattern.compile(
                "title=\"Déconnexion\".*</form>\\s*<span[^>]*class=\"hidden sm:block", Pattern.DOTALL)
                .matcher(html);
        assertThat(matcher.find()).isTrue();
    }

    /**
     * The opening tag of the menu link carrying the given label.
     *
     * @param html  the rendered page
     * @param label the label of the section
     * @return the opening tag of the menu link
     */
    private static String menuLink(String html, String label) {
        Matcher matcher = Pattern.compile("<a[^>]*>" + label + "</a>", Pattern.DOTALL).matcher(html);
        assertThat(matcher.find()).isTrue();
        return matcher.group();
    }
}
