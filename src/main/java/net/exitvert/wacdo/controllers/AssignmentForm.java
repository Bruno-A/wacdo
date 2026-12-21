package net.exitvert.wacdo.controllers;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * The form backing the creation of an assignment.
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
     */
    public AssignmentForm() {
        this.startDate = null;
    }

    /**
     * Builds the form for the creation of an assignment.
     *
     * @param startDate the day the collaborator joins the restaurant
     */
    public AssignmentForm(LocalDate startDate) {
        this.startDate = startDate;
    }
}
