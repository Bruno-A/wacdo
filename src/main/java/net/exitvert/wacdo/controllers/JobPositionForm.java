package net.exitvert.wacdo.controllers;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * The form backing the creation and the edition of a job position.
 *
 * <p>It is a web concern — the fields the form binds and the rules the browser and the server
 * agree on — so it lives next to the controller that reads it. The business rules stay in
 * {@link net.exitvert.wacdo.services.JobPositionService}.
 */
@Getter
@Setter
public class JobPositionForm {

    @NotBlank(message = "L'intitulé de la fonction est obligatoire.")
    @Size(max = 255, message = "L'intitulé de la fonction ne peut pas dépasser 255 caractères.")
    private String title;

    /**
     * Builds an empty form, for the creation of a job position.
     */
    public JobPositionForm() {
    }

    /**
     * @param title the title to display in the form, empty when creating a job position
     */
    public JobPositionForm(String title) {
        this.title = title;
    }
}
