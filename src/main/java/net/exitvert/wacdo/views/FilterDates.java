package net.exitvert.wacdo.views;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * The dates of the filter criteria.
 *
 * <p>A criterion comes from a form, and a mistyped date must not break the page: a date that
 * cannot be read is ignored, rather than refused. Every screen that filters on a date reads it
 * through this helper, so that they all behave the same way.
 */
public final class FilterDates {

    private FilterDates() {
    }

    /**
     * The date to read.
     *
     * @param date the date to read, ignored when blank
     * @return the date, {@code null} when it is blank or cannot be read
     */
    public static LocalDate parse(String date) {
        if (date == null || date.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }
}
