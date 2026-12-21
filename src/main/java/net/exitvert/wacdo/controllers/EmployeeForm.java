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

    private boolean admin;

    @Size(max = 255, message = "Le mot de passe ne peut pas dépasser 255 caractères.")
    private String password;

    /**
     * Builds an empty form, for the creation of a collaborator.
     */
    public EmployeeForm() {
        this.hireDate = LocalDate.now();
    }

    /**
     * Builds the form for the edition of a collaborator.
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
