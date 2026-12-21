package net.exitvert.wacdo.services;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Raised when an assignment starts before the collaborator was hired.
 */
public class StartDateBeforeHireDateException extends RuntimeException {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Builds the exception of an assignment that starts before the hire date.
     *
     * @param startDate    the day the collaborator joins the restaurant
     * @param employeeName the name of the collaborator being assigned
     * @param hireDate     the day the collaborator joined the company
     */
    public StartDateBeforeHireDateException(LocalDate startDate, String employeeName, LocalDate hireDate) {
        super("La date de début ne peut pas précéder la date d’embauche de " + employeeName + " : "
                + DATE_FORMAT.format(hireDate) + ".");
    }
}
