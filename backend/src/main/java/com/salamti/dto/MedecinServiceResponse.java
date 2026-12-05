package com.salamti.dto;

import java.util.List;

/** Médecin « en service » aujourd'hui : horaires du jour, état et charge (US22). */
public record MedecinServiceResponse(Long id, String nom, String specialite, String service, List<String> horaires,
                                     String statut, String patientEnCours, int enAttente, int termines,
                                     int rendezVousTotal) {
}
