package net.exitvert.wacdo.services;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Raised when an assignment ends before it starts.
 */
public class EndDateBeforeStartDateException extends RuntimeException {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Builds the exception of an assignment that ends before it starts.
     *
     * @param startDate the day the collaborator joined the restaurant
     * @param endDate   the day the collaborator left it
     */
    public EndDateBeforeStartDateException(LocalDate startDate, LocalDate endDate) {
        super("La date de fin (" + DATE_FORMAT.format(endDate) + ") ne peut pas précéder la date de début ("
                + DATE_FORMAT.format(startDate) + ").");
    }
}
