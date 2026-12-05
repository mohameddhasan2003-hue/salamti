package com.salamti.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

/** La date de naissance et les allergies ne sont prises en compte que pour un patient. */
public record ProfilUpdateRequest(
        @NotBlank(message = "Le nom est obligatoire") String nom,
        @NotBlank(message = "Le prénom est obligatoire") String prenom,
        String telephone,
        String photo,
        LocalDate dateNaissance,
        String allergies) {
}