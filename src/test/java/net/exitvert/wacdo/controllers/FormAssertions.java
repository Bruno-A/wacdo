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
     */
    static void assertFieldIsFocused(String html, String name) {
        assertThat(inputTag(html, name)).contains("autofocus");
    }

    /**
     * Asserts that the field of the given name does not take the focus: only the first field of
     * a form does.
     */
    static void assertFieldIsNotFocused(String html, String name) {
        assertThat(inputTag(html, name)).doesNotContain("autofocus");
    }

    /** The opening tag of the input carrying the given identifier. */
    private static String inputTag(String html, String name) {
        Matcher matcher = Pattern.compile("<input[^>]*id=\"" + name + "\"[^>]*>").matcher(html);

        assertThat(matcher.find()).isTrue();
        return matcher.group();
    }
}
