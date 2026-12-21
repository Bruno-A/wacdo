package net.exitvert.wacdo.repositories;

import java.text.Normalizer;
import java.util.Locale;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;

/**
 * Folds the French accents of a text, so that the searches and the sorts ignore them.
 */
public final class FrenchText {

    private static final String APOSTROPHE = "’";

    private static final String ACCENTED = "ÀÁÂÃÄÅÇÈÉÊËÌÍÎÏÑÒÓÔÕÖÙÚÛÜÝŸàáâãäåçèéêëìíîïñòóôõöùúûüýÿ" + APOSTROPHE;

    private static final String PLAIN = withoutAccents(ACCENTED).replace(APOSTROPHE, "'");

    private FrenchText() {
    }

    /**
     * The value of the column, in lower case and without its accents.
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

    private static String withoutAccents(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
