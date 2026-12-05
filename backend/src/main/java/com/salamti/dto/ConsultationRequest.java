package com.salamti.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Saisie manuelle du médecin : le diagnostic est obligatoire. */
public record ConsultationRequest(
        @Size(max = 255, message = "Le motif est trop long (255 caractères au maximum)") String motif,
        String examenClinique,
        @NotBlank(message = "Le diagnostic est obligatoire")
        @Size(max = 255, message = "Le diagnostic est trop long (255 caractères au maximum)") String diagnostic,
        String notes) {
}
