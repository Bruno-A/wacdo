package net.exitvert.wacdo.services;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Raised when an assignment starts before the collaborator was hired.
 *
 * <p>A collaborator cannot be in post before the day he joined the company: the assignment and
 * the hire date would tell two different stories about the same career, and the application
 * has to refuse the one that cannot be true.
 *
 * <p>The message names the collaborator and gives his hire date: the administrator reads the
 * reason of the refusal without having to look for it in the list of the collaborators.
 */
public class StartDateBeforeHireDateException extends RuntimeException {

    /** The format of a date in a message: the French one, like everywhere else. */
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LocalDate startDate;

    private final String employeeName;

    private final LocalDate hireDate;

    /**
     * Builds the exception of an assignment that starts before the hire date.
     *
     * @param startDate    the day the collaborator joins the restaurant
     * @param employeeName the name of the collaborator being assigned
     * @param hireDate     the day the collaborator joined the company
     */
    public StartDateBeforeHireDateException(LocalDate startDate, String employeeName, LocalDate hireDate) {
        super("La date de début ne peut pas précéder la date d'embauche de " + employeeName + " : "
                + DATE_FORMAT.format(hireDate) + ".");
        this.startDate = startDate;
        this.employeeName = employeeName;
        this.hireDate = hireDate;
    }

    /**
     * The day the collaborator joins the restaurant.
     *
     * @return the start date of the assignment
     */
    public LocalDate getStartDate() {
        return startDate;
    }

    /**
     * The name of the collaborator being assigned.
     *
     * @return the name of the collaborator
     */
    public String getEmployeeName() {
        return employeeName;
    }

    /**
     * The day the collaborator joined the company.
     *
     * @return the hire date of the collaborator
     */
    public LocalDate getHireDate() {
        return hireDate;
    }
}
