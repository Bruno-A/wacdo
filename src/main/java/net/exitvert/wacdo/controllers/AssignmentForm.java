package net.exitvert.wacdo.controllers;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * The form backing the creation of an assignment.
 *
 * <p>It is a web concern — the fields the form binds and the rules the browser and the server
 * agree on — so it lives next to the controller that reads it. The business rules stay in
 * {@link net.exitvert.wacdo.services.AssignmentService}.
 *
 * <p>The restaurant is not a field of the form: it comes from the path of the screen, and it is
 * the restaurant whose team is being completed.
 */
@Getter
@Setter
public class AssignmentForm {

    @NotNull(message = "Le collaborateur est obligatoire.")
    private Long employeeId;

    @NotNull(message = "La fonction est obligatoire.")
    private Long jobPositionId;

    @NotNull(message = "La date de début est obligatoire.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    /**
     * Builds the empty form the browser sends back.
     *
     * <p>Spring binds the request parameters into a form it builds itself, and it needs a
     * constructor without argument to do so. The start date is then the one the user typed, or
     * nothing at all when he left the field empty.
     */
    public AssignmentForm() {
        this.startDate = null;
    }

    /**
     * Builds the form for the creation of an assignment.
     *
     * <p>The start date is the current date: a collaborator joins a restaurant most often
     * today, and the field stays editable. The current day comes from the clock of the
     * application, so that the screen and the rules of the domain read the same day.
     *
     * @param startDate the day the collaborator joins the restaurant
     */
    public AssignmentForm(LocalDate startDate) {
        this.startDate = startDate;
    }
}
