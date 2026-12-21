package net.exitvert.wacdo.controllers;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * The form backing the edition of an assignment.
 */
@Getter
@Setter
public class AssignmentEditForm {

    @NotNull(message = "La fonction est obligatoire.")
    private Long jobPositionId;

    @NotNull(message = "La date de début est obligatoire.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;
}
