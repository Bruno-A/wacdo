package net.exitvert.wacdo.repositories;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Folds the French accents of a text, so that the searches and the sorts ignore them.
 *
 * <p>A French user typing "equipier" expects to find "Équipier polyvalent", and a list sorted
 * alphabetically has to place "Équipier" before "Manager". Both behaviours need the accented
 * characters to be replaced by their unaccented counterpart before the comparison.
 *
 * <p>The folding is done by the database with the standard {@code translate(string, string,
 * string)} function, which H2 and PostgreSQL both implement, so that the sort and the filter
 * stay in the database. The searched value is folded the same way in Java, before being bound
 * as a parameter.
 */
public final class FrenchText {

    /** The accented characters of the French alphabet, upper case first. */
    private static final String ACCENTED = "ÀÁÂÃÄÅÇÈÉÊËÌÍÎÏÑÒÓÔÕÖÙÚÛÜÝŸàáâãäåçèéêëìíîïñòóôõöùúûüýÿ";

    /**
     * The unaccented counterpart of each character of {@link #ACCENTED}, in the same order.
     *
     * <p>It is computed rather than written by hand, so that the two strings cannot drift apart:
     * the {@code translate} function pairs them by their position.
     */
    private static final String PLAIN = withoutAccents(ACCENTED);

    private FrenchText() {
    }

    /** The accented characters and their unaccented counterpart, as SQL literals. */
    public static String accented() {
        return ACCENTED;
    }

    public static String plain() {
        return PLAIN;
    }

    /**
     * The text without its accents and in lower case.
     *
     * <p>It is the Java counterpart of the folding done by the database: both sides of a
     * comparison have to be folded the same way for the comparison to be meaningful.
     */
    public static String fold(String text) {
        String folded = text.toLowerCase(Locale.ROOT);
        for (int i = 0; i < ACCENTED.length(); i++) {
            folded = folded.replace(ACCENTED.charAt(i), PLAIN.charAt(i));
        }
        return folded;
    }

    /**
     * The text without its diacritical marks.
     *
     * <p>The normalisation splits every accented character into its base character and its
     * marks, so removing the marks leaves exactly one character per accented character.
     */
    private static String withoutAccents(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
