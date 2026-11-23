package net.exitvert.wacdo.controllers;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * The form backing the creation of a collaborator.
 *
 * <p>It is a web concern — the fields the form binds and the rules the browser and the server
 * agree on — so it lives next to the controller that reads it. The business rules stay in
 * {@link net.exitvert.wacdo.services.EmployeeService}.
 *
 * <p>The property of the administration rights is named {@code admin}: the form binder knows
 * the property by that name, and not by {@code isAdmin}.
 */
@Getter
@Setter
public class EmployeeForm {

    @NotBlank(message = "Le nom du collaborateur est obligatoire.")
    @Size(max = 255, message = "Le nom du collaborateur ne peut pas dépasser 255 caractères.")
    private String lastName;

    @NotBlank(message = "Le prénom du collaborateur est obligatoire.")
    @Size(max = 255, message = "Le prénom du collaborateur ne peut pas dépasser 255 caractères.")
    private String firstName;

    @NotBlank(message = "L'email du collaborateur est obligatoire.")
    @Email(message = "L'email du collaborateur n'est pas valide.")
    @Size(max = 255, message = "L'email du collaborateur ne peut pas dépasser 255 caractères.")
    private String email;

    @NotNull(message = "La date d'embauche du collaborateur est obligatoire.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hireDate;

    /**
     * Grants access to the administration screens.
     */
    private boolean admin;

    /**
     * The password of the collaborator, empty when the collaborator has no access to the
     * application.
     */
    @Size(max = 255, message = "Le mot de passe ne peut pas dépasser 255 caractères.")
    private String password;

    /**
     * Builds an empty form, for the creation of a collaborator.
     *
     * <p>The hire date is the current date: a collaborator is most often hired today, and the
     * field stays editable.
     */
    public EmployeeForm() {
        this.hireDate = LocalDate.now();
    }
}
