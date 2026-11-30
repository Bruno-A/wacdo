package net.exitvert.wacdo.controllers;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * The form backing the creation of an assignment for a collaborator.
 *
 * <p>It is a web concern — the fields the form binds and the rules the browser and the server
 * agree on — so it lives next to the controller that reads it. The business rules stay in
 * {@link net.exitvert.wacdo.services.AssignmentService}.
 *
 * <p>The collaborator is not a field of the form: he comes from the path of the screen, and he
 * is the collaborator who is being assigned. The restaurant is the one the collaborator joins,
 * and the administrator chooses it.
 */
@Getter
@Setter
public class EmployeeAssignmentForm {

    @NotNull(message = "Le restaurant est obligatoire.")
    private Long restaurantId;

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
    public EmployeeAssignmentForm() {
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
    public EmployeeAssignmentForm(LocalDate startDate) {
        this.startDate = startDate;
    }
}
