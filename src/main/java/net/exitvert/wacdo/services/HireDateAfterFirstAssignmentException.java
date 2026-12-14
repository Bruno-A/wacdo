package net.exitvert.wacdo.services;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Raised when the hire date of a collaborator is moved after the start of his first assignment.
 *
 * <p>A collaborator cannot be in post before the day he joined the company: an assignment and a
 * hire date that tell two different stories about the same career cannot both be true. The
 * application refuses the hire date that would break the rule.
 *
 * <p>The message names the collaborator and gives the date that blocks the edition: the
 * administrator reads the reason of the refusal without having to look for it.
 */
public class HireDateAfterFirstAssignmentException extends RuntimeException {

    /** The format of a date in a message: the French one, like everywhere else. */
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Builds the exception of a hire date that follows the first assignment of the collaborator.
     *
     * @param hireDate            the day the collaborator would have joined the company
     * @param employeeName        the name of the collaborator being edited
     * @param firstAssignmentDate the day his first assignment starts
     */
    public HireDateAfterFirstAssignmentException(LocalDate hireDate, String employeeName,
            LocalDate firstAssignmentDate) {
        super("La date d’embauche de " + employeeName + " ne peut pas être postérieure au début de sa première "
                + "affectation : " + DATE_FORMAT.format(firstAssignmentDate) + ".");
    }
}
