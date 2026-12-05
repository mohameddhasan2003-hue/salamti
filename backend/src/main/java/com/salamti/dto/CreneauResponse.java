package com.salamti.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalTime;

/**
 * Un créneau de consultation saisi par le médecin. Le nom du patient n'est renseigné que pour le médecin et
 * l'administrateur ; l'identifiant sert au médecin pour supprimer son créneau.
 */
public record CreneauResponse(LocalTime heureDebut, LocalTime heureFin, boolean libre,
                              @JsonInclude(JsonInclude.Include.NON_NULL) String patient,
                              @JsonInclude(JsonInclude.Include.NON_NULL) Long id) {
}
