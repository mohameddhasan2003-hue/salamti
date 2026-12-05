package com.salamti.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record RendezVousRequest(
        @NotNull(message = "Le médecin est obligatoire") Long medecinId,
        @NotNull(message = "La date est obligatoire") LocalDate date,
        @NotNull(message = "L'heure est obligatoire") LocalTime heureDebut,
        @Size(max = 255, message = "Le motif ne doit pas dépasser 255 caractères") String motif) {
}
