package net.exitvert.wacdo.services;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Raised when an assignment ends before it starts.
 *
 * <p>An assignment is a period: it starts on a day, and it ends on a day — the last day the
 * collaborator works. A period that ends before it starts cannot be true, and the application has
 * to refuse it rather than to store a row nobody can read.
 *
 * <p>The three states of an assignment share the whole space only when that rule holds: an
 * assignment that has not started yet is planned, one that is over is ended, and one that covers
 * the day is running.
 */
public class EndDateBeforeStartDateException extends RuntimeException {

    /** The format of a date in a message: the French one, like everywhere else. */
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LocalDate startDate;

    private final LocalDate endDate;

    /**
     * Builds the exception of an assignment that ends before it starts.
     *
     * @param startDate the day the collaborator joined the restaurant
     * @param endDate   the day the collaborator left it
     */
    public EndDateBeforeStartDateException(LocalDate startDate, LocalDate endDate) {
        super("La date de fin (" + DATE_FORMAT.format(endDate) + ") ne peut pas précéder la date de début ("
                + DATE_FORMAT.format(startDate) + ").");
        this.startDate = startDate;
        this.endDate = endDate;
    }

    /**
     * The day the collaborator joined the restaurant.
     *
     * @return the start date of the assignment
     */
    public LocalDate getStartDate() {
        return startDate;
    }

    /**
     * The day the collaborator left the restaurant.
     *
     * @return the end date of the assignment
     */
    public LocalDate getEndDate() {
        return endDate;
    }
}
