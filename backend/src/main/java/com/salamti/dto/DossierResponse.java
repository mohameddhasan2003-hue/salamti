package com.salamti.dto;

import java.time.LocalDate;
import java.util.List;

/** Dossier médical vu par un médecin qui suit le patient (US25 et US26). */
public record DossierResponse(Long patientId, String nom, String prenom, LocalDate dateNaissance, String telephone,
                              String allergies, String motifRendezVous, HistoriqueItem derniereConsultation,
                              List<HistoriqueItem> historique) {
}
