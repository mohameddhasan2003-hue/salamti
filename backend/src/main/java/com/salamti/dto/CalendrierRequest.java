package com.salamti.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Calendrier complet du médecin : durée d'une consultation et horaires par jour. */
public record CalendrierRequest(
        @NotNull(message = "La durée de consultation est obligatoire")
        @Min(value = 5, message = "La durée doit être comprise entre 5 et 240 minutes")
        @Max(value = 240, message = "La durée doit être comprise entre 5 et 240 minutes")
        Integer dureeConsultation,
        @NotNull(message = "Les horaires sont obligatoires") @Valid List<HoraireRequest> horaires) {
}
