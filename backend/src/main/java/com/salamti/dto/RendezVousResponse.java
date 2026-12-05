package com.salamti.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record RendezVousResponse(Long id, Long medecinId, String medecin, String specialite,
                                 Long patientId, String patient, LocalDate date, LocalTime heureDebut,
                                 LocalTime heureFin, String motif, String statut,
                                 String ticketNumero, String ticketStatut) {
}
