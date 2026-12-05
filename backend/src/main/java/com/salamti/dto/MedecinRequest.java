package com.salamti.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Création et modification d'un médecin. Le mot de passe est obligatoire à la création seulement. */
public record MedecinRequest(
        @NotBlank(message = "Le nom est obligatoire") String nom,
        @NotBlank(message = "Le prénom est obligatoire") String prenom,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") String email,
        String telephone,
        @NotNull(message = "La spécialité est obligatoire") Long specialiteId,
        @NotNull(message = "Le service est obligatoire") Long serviceId,
        @Min(value = 5, message = "Durée minimale : 5 minutes") @Max(value = 240, message = "Durée maximale : 240 minutes") Integer dureeConsultation,
        String motDePasse) {
}