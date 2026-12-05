package com.salamti.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/** Créneau saisi par le médecin lui-même. */
public record CreneauSaisiRequest(
        @NotNull(message = "La date est obligatoire") LocalDate date,
        @NotNull(message = "L'heure de début est obligatoire") LocalTime heureDebut,
        @NotNull(message = "L'heure de fin est obligatoire") LocalTime heureFin) {
}
