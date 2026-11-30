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

    @NotBlank(message = "L’email du collaborateur est obligatoire.")
    @Email(message = "L’email du collaborateur n’est pas valide.")
    @Size(max = 255, message = "L’email du collaborateur ne peut pas dépasser 255 caractères.")
    private String email;

    @NotNull(message = "La date d’embauche du collaborateur est obligatoire.")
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

    /**
     * Builds the form for the edition of a collaborator.
     *
     * <p>The form holds the values the collaborator carries, so that the administrator edits
     * what is there and not what he remembers of it. The hire date is the one of the
     * collaborator, and not the current day.
     *
     * <p>The password stays empty: it is stored hashed, it is never displayed, and an empty
     * field means that the password is not changed.
     *
     * @param lastName  the last name of the collaborator
     * @param firstName the first name of the collaborator
     * @param email     the email of the collaborator
     * @param hireDate  the date the collaborator was hired
     * @param admin     whether the collaborator reaches the administration screens
     */
    public EmployeeForm(String lastName, String firstName, String email, LocalDate hireDate, boolean admin) {
        this.lastName = lastName;
        this.firstName = firstName;
        this.email = email;
        this.hireDate = hireDate;
        this.admin = admin;
    }
}
