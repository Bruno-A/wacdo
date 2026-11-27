package net.exitvert.wacdo.controllers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Assertions on the forms of the screens.
 */
final class FormAssertions {

    private FormAssertions() {
    }

    /**
     * Asserts that the field of the given name takes the focus when the page opens, so that the
     * user can type without clicking the field first.
     *
     * @param html the rendered page
     * @param name the identifier of the field
     */
    public static void assertFieldIsFocused(String html, String name) {
        assertThat(fieldTag(html, name)).contains("autofocus");
    }

    /**
     * Asserts that the field of the given name does not take the focus: only the first field of
     * a form does.
     *
     * @param html the rendered page
     * @param name the identifier of the field
     */
    public static void assertFieldIsNotFocused(String html, String name) {
        assertThat(fieldTag(html, name)).doesNotContain("autofocus");
    }

    /**
     * The opening tag of the field carrying the given identifier.
     *
     * <p>The field is an input or a select: both of them hold a value the user chooses.
     *
     * @param html the rendered page
     * @param name the identifier of the field
     * @return the opening tag of the field
     */
    private static String fieldTag(String html, String name) {
        Matcher matcher = Pattern.compile("<(?:input|select)[^>]*id=\"" + name + "\"[^>]*>").matcher(html);

        assertThat(matcher.find()).isTrue();
        return matcher.group();
    }
}
