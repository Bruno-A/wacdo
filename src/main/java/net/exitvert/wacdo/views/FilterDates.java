package net.exitvert.wacdo.views;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * The dates of the filter criteria.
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
