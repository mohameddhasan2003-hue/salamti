package com.salamti.dto;

import com.salamti.model.JourSemaine;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record HoraireRequest(
        @NotNull(message = "Le jour est obligatoire") JourSemaine jour,
        @NotNull(message = "L'heure de début est obligatoire") LocalTime heureDebut,
        @NotNull(message = "L'heure de fin est obligatoire") LocalTime heureFin) {
}
