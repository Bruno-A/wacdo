package net.exitvert.wacdo.controllers;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * The form backing the creation and the edition of a restaurant.
 *
 * <p>It is a web concern — the fields the form binds and the rules the browser and the server
 * agree on — so it lives next to the controller that reads it. The business rules stay in
 * {@link net.exitvert.wacdo.services.RestaurantService}.
 */
@Getter
@Setter
public class RestaurantForm {

    @NotBlank(message = "Le nom du restaurant est obligatoire.")
    @Size(max = 255, message = "Le nom du restaurant ne peut pas dépasser 255 caractères.")
    private String name;

    @NotBlank(message = "L’adresse du restaurant est obligatoire.")
    @Size(max = 255, message = "L’adresse du restaurant ne peut pas dépasser 255 caractères.")
    private String address;

    @NotBlank(message = "Le code postal du restaurant est obligatoire.")
    @Size(max = 255, message = "Le code postal du restaurant ne peut pas dépasser 255 caractères.")
    private String postalCode;

    @NotBlank(message = "La ville du restaurant est obligatoire.")
    @Size(max = 255, message = "La ville du restaurant ne peut pas dépasser 255 caractères.")
    private String city;

    /**
     * Builds an empty form, for the creation of a restaurant.
     */
    public RestaurantForm() {
    }

    /**
     * Builds the form of a restaurant being edited, holding the values it carries.
     *
     * @param name       the name of the restaurant
     * @param address    the address of the restaurant
     * @param postalCode the postal code of the restaurant
     * @param city       the city of the restaurant
     */
    public RestaurantForm(String name, String address, String postalCode, String city) {
        this.name = name;
        this.address = address;
        this.postalCode = postalCode;
        this.city = city;
    }
}
