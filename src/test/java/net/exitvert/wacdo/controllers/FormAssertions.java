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
     * Asserts that the label and the field carrying the given name are siblings.
     *
     * @param html the rendered page
     * @param name the identifier of the field
     */
    public static void assertFieldIsNotWrapped(String html, String name) {
        Matcher labelTag = Pattern.compile("<label[^>]*for=\"" + name + "\"[^>]*>.*?</label>", Pattern.DOTALL)
                .matcher(html);
        Matcher fieldTag = Pattern.compile("<(?:input|select)[^>]*id=\"" + name + "\"[^>]*>").matcher(html);

        assertThat(labelTag.find()).isTrue();
        assertThat(fieldTag.find()).isTrue();
        assertThat(html.substring(labelTag.end(), fieldTag.start())).doesNotContain("<");
    }

    private static String fieldTag(String html, String name) {
        Matcher matcher = Pattern.compile("<(?:input|select)[^>]*id=\"" + name + "\"[^>]*>").matcher(html);

        assertThat(matcher.find()).isTrue();
        return matcher.group();
    }
}
