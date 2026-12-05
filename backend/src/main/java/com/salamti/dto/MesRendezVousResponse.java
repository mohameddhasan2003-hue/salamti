package com.salamti.dto;

import java.util.List;

/** Les deux listes du patient : à venir, puis passés (ou annulés). */
public record MesRendezVousResponse(List<RendezVousResponse> aVenir, List<RendezVousResponse> passes) {
}
