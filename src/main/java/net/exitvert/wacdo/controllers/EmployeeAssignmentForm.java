package net.exitvert.wacdo.controllers;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * The form backing the creation of an assignment for a collaborator.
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
     */
    public EmployeeAssignmentForm() {
        this.startDate = null;
    }

    /**
     * Builds the form for the creation of an assignment.
     *
     * @param startDate the day the collaborator joins the restaurant
     */
    public EmployeeAssignmentForm(LocalDate startDate) {
        this.startDate = startDate;
    }
}
