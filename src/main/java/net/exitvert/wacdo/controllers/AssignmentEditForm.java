package net.exitvert.wacdo.controllers;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * The form backing the edition of an assignment.
 *
 * <p>It is a web concern — the fields the form binds and the rules the browser and the server
 * agree on — so it lives next to the controller that reads it. The business rules stay in
 * {@link net.exitvert.wacdo.services.AssignmentService}.
 *
 * <p>The collaborator and the restaurant are not fields of the form: the collaborator comes from
 * the path of the screen, and the restaurant is the one the assignment belongs to. Neither of them
 * can be changed by the request.
 */
@Getter
@Setter
public class AssignmentEditForm {

    @NotNull(message = "La fonction est obligatoire.")
    private Long jobPositionId;

    @NotNull(message = "La date de début est obligatoire.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    /**
     * The day the collaborator leaves the restaurant, the last day he works there.
     *
     * <p>It is optional: an assignment without an end date goes on. It may be in the future, and
     * that is how a rotation is prepared.
     */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;
}
