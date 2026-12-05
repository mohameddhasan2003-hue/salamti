package com.salamti.dto;

/** Un service ou une spécialité, avec le nombre de médecins rattachés. */
public record ReferentielResponse(Long id, String nom, long nbMedecins) {
}