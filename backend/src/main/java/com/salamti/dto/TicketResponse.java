package com.salamti.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record TicketResponse(Long id, String numero, Long rendezVousId, Long medecinId, String medecin, String patient,
                             LocalDate date, LocalTime heureDebut, String statut, int position,
                             int personnesDevant, int attenteEstimeeMinutes) {
}
