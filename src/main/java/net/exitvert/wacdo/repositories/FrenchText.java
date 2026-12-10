package net.exitvert.wacdo.repositories;

import java.text.Normalizer;
import java.util.Locale;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;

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

    /** The typographic apostrophe, the one the interface uses. */
    private static final String APOSTROPHE = "’";

    /**
     * The accented characters of the French alphabet, upper case first, and the typographic
     * apostrophe.
     *
     * <p>The apostrophe is not an accented character, but it is folded as well: the interface
     * writes it with the typographic one, and a user types either. Folding them together makes
     * the two the same character for every comparison of the application.
     */
    private static final String ACCENTED = "ÀÁÂÃÄÅÇÈÉÊËÌÍÎÏÑÒÓÔÕÖÙÚÛÜÝŸàáâãäåçèéêëìíîïñòóôõöùúûüýÿ" + APOSTROPHE;

    /**
     * The unaccented counterpart of each character of {@link #ACCENTED}, in the same order.
     *
     * <p>It is computed rather than written by hand, so that the two strings cannot drift apart:
     * the {@code translate} function pairs them by their position.
     *
     * <p>The typographic apostrophe is the one exception: it has no diacritic to strip, and its
     * counterpart is the ASCII apostrophe.
     */
    private static final String PLAIN = withoutAccents(ACCENTED).replace(APOSTROPHE, "'");

    private FrenchText() {
    }

    /**
     * The value of the column, in lower case and without its accents.
     *
     * <p>It is the expression the filters and the sorts compare, so that every text comparison
     * of the application ignores the case and the accents.
     *
     * @param builder the criteria builder of the query
     * @param column  the column to fold
     * @return the expression of the column, in lower case and without its accents
     */
    public static Expression<String> folded(CriteriaBuilder builder, Path<String> column) {
        return builder.function("translate", String.class, builder.lower(column),
                builder.literal(ACCENTED), builder.literal(PLAIN));
    }

    /**
     * The predicate matching the rows whose column contains the searched text.
     *
     * <p>Both sides are folded, so that the comparison ignores the case and the accents. The
     * searched value is folded in Java because it is bound as a parameter, and the wildcards it
     * may contain are escaped, because a searched value is data and not a pattern.
     *
     * @param builder  the criteria builder of the query
     * @param column   the column to compare
     * @param searched the searched text, which must not be blank
     * @return the predicate matching the rows whose column contains the searched text
     */
    public static Predicate contains(CriteriaBuilder builder, Path<String> column, String searched) {
        String pattern = "%" + LikePattern.escape(fold(searched)) + "%";
        return builder.like(folded(builder, column), pattern, LikePattern.ESCAPE);
    }

    /**
     * The predicate matching the rows whose column is the searched text.
     *
     * <p>Both sides are folded, so that the comparison ignores the case and the accents. It is
     * the exact comparison, and not the one of {@link #contains}: the criterion is a choice among
     * a list, and "Cuisinier" must not match "Cuisinier chef".
     *
     * @param builder  the criteria builder of the query
     * @param column   the column to compare
     * @param searched the searched text, which must not be blank
     * @return the predicate matching the rows whose column is the searched text
     */
    public static Predicate equalsFolded(CriteriaBuilder builder, Path<String> column, String searched) {
        return builder.equal(folded(builder, column), fold(searched));
    }

    /**
     * The accented characters and their unaccented counterpart, as SQL literals.
     *
     * @return the accented characters
     */
    public static String accented() {
        return ACCENTED;
    }

    /**
     * The unaccented counterpart of the accented characters, as SQL literals.
     *
     * @return the unaccented counterpart of the accented characters
     */
    public static String plain() {
        return PLAIN;
    }

    /**
     * The text without its accents and in lower case.
     *
     * <p>It is the Java counterpart of the folding done by the database: both sides of a
     * comparison have to be folded the same way for the comparison to be meaningful.
     *
     * @param text the text to fold
     * @return the text folded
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
     *
     * @param text the text to strip
     * @return the text without its diacritical marks
     */
    private static String withoutAccents(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
