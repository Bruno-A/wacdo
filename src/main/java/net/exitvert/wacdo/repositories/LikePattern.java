package net.exitvert.wacdo.repositories;

/**
 * Escapes the wildcards of a SQL {@code LIKE} pattern.
 */
public final class LikePattern {

    /** The character escaping the wildcards in the generated patterns. */
    public static final char ESCAPE = '\\';

    private LikePattern() {
    }

    /**
     * Returns the value with the wildcards escaped, ready to be used in a {@code LIKE} pattern.
     *
     * @param value the searched value
     * @return the value with the wildcards escaped
     */
    public static String escape(String value) {
        return value.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
